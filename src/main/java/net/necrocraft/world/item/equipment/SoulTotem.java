package net.necrocraft.world.item.equipment;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.necrocraft.core.ModAttachments;
import net.necrocraft.util.AdvancementUtil;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.registry.MinionRegistry;
import net.necrocraft.world.item.ModDataComponents;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusTrigger;
import net.necrocraft.world.item.bonus.BonusType;
import net.necrocraft.world.item.bonus.BonusUtil;
import net.necrocraft.world.item.component.SoulData;
import net.neoforged.neoforge.registries.DeferredItem;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The item half of the soul-capture mechanic (see {@code ModEvent#onMobDeath}).
 * <p>
 * An empty soul totem does nothing when used; once stamped with
 * {@link SoulData} (captured entity type, its equipment, and its bonuses),
 * using it spends experience points and summons a tamed {@link AbstractMinion}
 * of the captured type, owned by the user and re-equipped with the stored
 * gear and bonuses. The item's tooltip also reflects the stored soul data.
 */
public class SoulTotem extends Item {

    /** Equipment slots in the order they are stored in / read from {@link SoulData#equipment()}. */
    private static final EquipmentSlot[] EQUIPMENT_ORDER = new EquipmentSlot[] {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND,
            EquipmentSlot.OFFHAND
    };

    /** Flat experience-point cost charged for summoning, regardless of bonuses. */
    private static final int BASE_XP_COST = 5;
    /** Additional experience-point cost charged per bonus stored on the totem. */
    private static final int XP_COST_PER_BONUS = 3;

    /** @param properties the vanilla item properties for this item */
    public SoulTotem(Properties properties) {
        super(properties);
    }

    /**
     * Handles using the soul totem: if it carries no {@link SoulData}, the
     * interaction is passed through. Otherwise, on the server, this charges
     * the player the appropriate experience cost, resolves and spawns the
     * corresponding minion type, positions it at the player, equips it with
     * the stored gear, applies its stored bonuses, plays the summon effects,
     * and adds it to the world.
     * <p>
     * Experience is refunded and the interaction fails if the captured entity
     * type has no registered minion mapping, or if the minion entity fails
     * to spawn.
     *
     * @param level  the level the item is used in
     * @param player the player using the item
     * @param hand   the hand the item is held in
     * @return {@link InteractionResult#PASS} if the totem carries no soul data,
     *         {@link InteractionResult#SUCCESS} on successful summon (or immediately
     *         on the client side), {@link InteractionResult#FAIL} if the player
     *         lacks the experience or the minion could not be created
     */
    @Override
    public @NotNull InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        SoulData soulData = stack.get(ModDataComponents.SOUL_DATA.get());

        if (soulData == null) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if(player.hasData(ModAttachments.SOUL_GAUGE)){
            float gauge = player.getData(ModAttachments.SOUL_GAUGE);
            if(gauge >= 5) {
                player.setData(ModAttachments.SOUL_GAUGE, Math.max
                        (0, gauge-5));
                return minionInvocation(player, level, soulData);
            }
        }

        int xpCost = calculateXpCost(soulData);
        if (!consumeExperience(player, xpCost)) {
            return InteractionResult.FAIL;
        }

        InteractionResult result = minionInvocation(player, level, soulData);
        if(result.equals(InteractionResult.FAIL)){
            refundExperience(player, xpCost);
        }

        return result;
    }

    private InteractionResult minionInvocation(Player player, Level level, SoulData soulData){
        Optional<Holder.Reference<@NotNull EntityType<?>>> capturedType = BuiltInRegistries.ENTITY_TYPE.get(soulData.entityType());
        EntityType<? extends @NotNull AbstractMinion> minionType = MinionRegistry.getMinionFor(capturedType);
        if (minionType == null) {
            return InteractionResult.FAIL;
        }

        AbstractMinion minion = minionType.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (minion == null) {
            return InteractionResult.FAIL;
        }

        minion.setOwner(player);
        Vec3 spawnPos = getSpawnPositionInFront(player);
        minion.snapTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), 0.0F);
        equipMinion(minion, soulData);
        applyBonuses(minion, soulData);

        spawnSummonEffects((ServerLevel) level, minion);
        ((ServerLevel) level).addFreshEntity(minion);
        minion.fireSpawnTriggers();

        AdvancementUtil.grant((ServerPlayer) player, "first_servent");

        return InteractionResult.SUCCESS;
    }

    /** Horizontal distance, in blocks, in front of the player where the minion is summoned. */
    private static final double SUMMON_DISTANCE = 2.0;

    /**
     * Computes the point on the ground in front of the player where the
     * minion should appear, instead of directly on top of the player.
     * Casts straight down from a spot {@link #SUMMON_DISTANCE} blocks ahead
     * of the player (based on their look direction) to land on the nearest
     * surface, falling back to the player's own Y level if no ground is
     * found within a few blocks.
     *
     * @param player the summoning player
     * @return the world-space position to spawn the minion at
     */
    private static Vec3 getSpawnPositionInFront(Player player) {
        double yawRad = Math.toRadians(player.getYRot());
        double dx = -Math.sin(yawRad);
        double dz = Math.cos(yawRad);

        double targetX = player.getX() + dx * SUMMON_DISTANCE;
        double targetZ = player.getZ() + dz * SUMMON_DISTANCE;

        Level level = player.level();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(
                Mth.floor(targetX),
                Mth.floor(player.getY()) + 2,
                Mth.floor(targetZ));

        for (int i = 0; i < 6; i++) {
            if (!level.getBlockState(cursor).isAir() && level.getBlockState(cursor.above()).isAir()) {
                return new Vec3(targetX, cursor.getY() + 1.0, targetZ);
            }
            cursor.move(Direction.DOWN);
        }

        return new Vec3(targetX, player.getY(), targetZ);
    }

    /**
     * Copies the equipment stored in {@code soulData} onto the freshly
     * summoned minion, in {@link #EQUIPMENT_ORDER} slot order.
     *
     * @param minion   the minion to equip
     * @param soulData the soul data holding the stored equipment
     */
    private static void equipMinion(AbstractMinion minion, SoulData soulData) {
        List<ItemStack> equipment = soulData.equipment();
        for (int i = 0; i < EQUIPMENT_ORDER.length && i < equipment.size(); i++) {
            ItemStack piece = equipment.get(i);
            if (!piece.isEmpty()) {
                minion.setItemSlot(EQUIPMENT_ORDER[i], piece.copy());
            }
        }
    }

    /**
     * Computes the experience-point cost of summoning from this soul data:
     * a base cost plus a per-bonus surcharge.
     *
     * @param soulData the soul data to price
     * @return the total experience-point cost
     */
    private static int calculateXpCost(SoulData soulData) {
        int bonusCount = soulData.bonuses().size();
        return BASE_XP_COST + (XP_COST_PER_BONUS * bonusCount);
    }

    /**
     * Attempts to deduct {@code cost} experience points from the player.
     * Players in creative/instabuild mode are charged nothing but still succeed.
     *
     * @param player the player to charge
     * @param cost   the experience-point cost to deduct
     * @return {@code true} if the player had enough experience (or is exempt) and was charged
     */
    private static boolean consumeExperience(Player player, int cost) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        if (player.totalExperience < cost) {
            return false;
        }
        player.giveExperiencePoints(-cost);
        return true;
    }

    /**
     * Refunds {@code cost} experience points to the player after a failed
     * summon attempt, unless they are exempt from the charge.
     *
     * @param player the player to refund
     * @param cost   the experience-point amount to give back
     */
    private static void refundExperience(Player player, int cost) {
        if (!player.getAbilities().instabuild) {
            player.giveExperiencePoints(cost);
        }
    }

    private static void applyBonuses(AbstractMinion minion, SoulData soulData) {
        minion.setBonuses(soulData.bonuses());
        for (Identifier bonusId : soulData.bonuses()) {
            BonusUtil.resolve(bonusId).ifPresent(bonus -> {
                if(bonus.getBonusTrigger() == BonusTrigger.NONE) {
                    bonus.applyEffectes(minion);
                    if (isSyncedBonus(minion, bonus)) {
                        bonus.applySyncedEffect(minion);
                    }
                }
            });
        }

        minion.setHealth(minion.getMaxHealth());
    }

    /**
     * @param minion the minion whose synced bonus list is checked
     * @param bonus  the resolved bonus item to test
     * @return {@code true} if {@code bonus} is one of the minion type's synced bonus items
     */
    private static boolean isSyncedBonus(AbstractMinion minion, AbstractBonusItem bonus) {
        ArrayList<DeferredItem<@NotNull AbstractBonusItem>> synced = minion.getSyncedBonusItem();
        if (synced == null) {
            return false;
        }
        for (DeferredItem<@NotNull AbstractBonusItem> deferred : synced) {
            if (deferred.get() == bonus) {
                return true;
            }
        }
        return false;
    }

    /**
     * Plays the visual and audio cues that accompany a minion's summon:
     * a burst of soul particles centered on the minion, a ring of soul
     * fire at its feet, and a soul-escape sound effect.
     *
     * @param level  the server level to spawn the effects in
     * @param minion the freshly summoned minion to center the effects on
     */
    private static void spawnSummonEffects(ServerLevel level, AbstractMinion minion) {
        double x = minion.getX();
        double y = minion.getY() + minion.getBbHeight() / 2.0;
        double z = minion.getZ();
        double baseY = minion.getY() + 0.1;

        // Ring of soul fire around the minion's feet, giving a "summoning circle" read
        // instead of a random puff.
        int ringPoints = 16;
        double radius = Math.max(minion.getBbWidth() / 2.0 + 0.3, 0.6);
        for (int i = 0; i < ringPoints; i++) {
            double angle = (2 * Math.PI * i) / ringPoints;
            double px = x + radius * Math.cos(angle);
            double pz = z + radius * Math.sin(angle);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    px, baseY, pz, 1,
                    0.0, 0.02, 0.0, 0.01);
        }

        // Soul particles rising from the ring toward the minion's body.
        level.sendParticles(ParticleTypes.SOUL,
                x, y, z, 30,
                0.4, 0.5, 0.4, 0.05);

        // A denser burst centered on the torso for the "moment of arrival".
        level.sendParticles(ParticleTypes.SOUL,
                x, minion.getY() + minion.getBbHeight() * 0.75, z, 12,
                0.15, 0.15, 0.15, 0.02);

        level.playSound(null, minion.blockPosition(),
                SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /**
     * Builds the totem's tooltip: an empty totem shows a placeholder line;
     * a stamped totem shows the mob it will summon, followed by an optional
     * list of stored equipment pieces and an optional list of stored bonuses.
     * Falls back to an "unknown" warning if the stored entity type can no
     * longer be resolved from the registry.
     *
     * @param itemStack    the totem item stack being inspected
     * @param context      the tooltip context
     * @param display      the tooltip display settings
     * @param builder      consumer used to append tooltip lines
     * @param tooltipFlag  advanced-tooltip flag (shift/F3+H state)
     */
    @Override
    public void appendHoverText(@NotNull ItemStack itemStack,
                                @NotNull TooltipContext context,
                                @NotNull TooltipDisplay display,
                                @NotNull Consumer<Component> builder,
                                @NotNull TooltipFlag tooltipFlag) {

        super.appendHoverText(itemStack, context, display, builder, tooltipFlag);
        builder.accept(Component.empty());

        SoulData soulData = itemStack.get(ModDataComponents.SOUL_DATA.get());
        if (soulData == null) {
            builder.accept(Component.translatable("item.necrocraft.soul_totem.empty")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }

        Optional<Holder.Reference<@NotNull EntityType<?>>> capturedType =
                BuiltInRegistries.ENTITY_TYPE.get(soulData.entityType());

        if (capturedType.isEmpty()) {
            builder.accept(Component.translatable("item.necrocraft.soul_totem.unknown")
                    .withStyle(ChatFormatting.RED));
            return;
        }

        EntityType<?> entityType = capturedType.get().value();
        builder.accept(Component.translatable("item.necrocraft.soul_totem.summons",
                        entityType.getDescription())
                .withStyle(ChatFormatting.DARK_GRAY));

        List<ItemStack> equipment = soulData.equipment();
        boolean hasEquipment = equipment.stream().anyMatch(piece -> !piece.isEmpty());
        if (hasEquipment) {
            builder.accept(Component.empty());
            builder.accept(Component.translatable("item.necrocraft.soul_totem.equipment")
                    .withStyle(ChatFormatting.GRAY));
            for (ItemStack piece : equipment) {
                if (!piece.isEmpty()) {
                    builder.accept(Component.literal(" - ")
                            .append(piece.getHoverName())
                            .withStyle(ChatFormatting.DARK_GRAY));
                }
            }
        }

        List<Identifier> bonuses = soulData.bonuses();
        if (!bonuses.isEmpty()) {
            builder.accept(Component.empty());
            builder.accept(Component.translatable("item.necrocraft.soul_totem.bonuses")
                    .withStyle(ChatFormatting.GRAY));
            for (Identifier bonusId : bonuses) {
                BonusUtil.resolve(bonusId).ifPresent(bonus ->
                        builder.accept(Component.literal(" - ")
                                .append(new ItemStack(bonus).getHoverName())
                                .withStyle(ChatFormatting.DARK_GRAY)));
            }
        }
    }
}