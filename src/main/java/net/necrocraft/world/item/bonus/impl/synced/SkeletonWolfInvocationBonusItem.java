package net.necrocraft.world.item.bonus.impl.synced;

import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.necrocraft.sounds.ModSounds;
import net.necrocraft.world.entity.ModEntity;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.monster.skeleton.SkeletonWolf;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusTrigger;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SkeletonWolfInvocationBonusItem extends AbstractBonusItem {

    private static final int WOLF_COUNT = 3;
    private static final int REFILL_INTERVAL = 20 * 5;
    private static final float REFILL_CHANCE = 0.5F;
    private static final int WOLF_LIFETIME = 20 * 15;
    private static final int COOLDOWN = 20 * 60;
    private static final int USE_DURATION = 20 * 7;
    private static final float SOUND_RANGE = 256.0F;
    private static final int HORN_VARIANT = 5;
    private static final double SPAWN_RADIUS = 2.0D;
    private static final String SUMMONED_WOLVES_KEY = "necrocraft:summoned_wolves";

    public SkeletonWolfInvocationBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        playHorn(level, player);
        player.getCooldowns().addCooldown(stack, COOLDOWN);
        player.awardStat(Stats.ITEM_USED.get(this));

        if (level instanceof ServerLevel serverLevel) {
            summonWolves(serverLevel, player, player, WOLF_COUNT, true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity user) {
        return USE_DURATION;
    }

    @Override
    public @NotNull ItemUseAnimation getUseAnimation(@NotNull ItemStack stack) {
        return ItemUseAnimation.TOOT_HORN;
    }

    private static void playHorn(Level level, Player player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.SKELETON_WOLF_HORN_CALL.get(), SoundSource.PLAYERS, 4.0F, 1.0F);
        level.gameEvent(GameEvent.INSTRUMENT_PLAY, player.position(), GameEvent.Context.of(player));
    }

    private static List<UUID> summonWolves(ServerLevel level, LivingEntity center, LivingEntity master, int count, boolean hornPlayed) {
        List<UUID> summoned = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            SkeletonWolf wolf = ModEntity.SKELETON_WOLF.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (wolf == null) continue;

            double angle = 2.0D * Math.PI * i / WOLF_COUNT;
            wolf.snapTo(
                    center.getX() + Math.cos(angle) * SPAWN_RADIUS,
                    center.getY(),
                    center.getZ() + Math.sin(angle) * SPAWN_RADIUS,
                    center.getYRot(), 0.0F);

            if (!level.noCollision(wolf)) {
                wolf.snapTo(center.getX(), center.getY(), center.getZ(), center.getYRot(), 0.0F);
            }

            wolf.setMaster(master);

            if(hornPlayed) {
                wolf.setLifetime(WOLF_LIFETIME);
            }

            if (level.addFreshEntity(wolf)) {
                summoned.add(wolf.getUUID());
                wolf.spawnSoulFlames(level);
            }
        }
        return summoned;
    }

    private static List<UUID> readSummonedWolves(AbstractMinion minion) {
        return new ArrayList<>(minion.getPersistentData()
                .read(SUMMONED_WOLVES_KEY, UUIDUtil.CODEC.listOf())
                .orElse(List.of()));
    }

    private static void saveSummonedWolves(AbstractMinion minion, List<UUID> wolves) {
        if (wolves.isEmpty()) {
            minion.getPersistentData().remove(SUMMONED_WOLVES_KEY);
        } else {
            minion.getPersistentData().store(SUMMONED_WOLVES_KEY, UUIDUtil.CODEC.listOf(), wolves);
        }
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.PASSIVE;
    }

    @Override
    public @NotNull BonusTrigger getBonusTrigger() {
        return BonusTrigger.ON_SPAWN;
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {
        if (minion.level() instanceof ServerLevel serverLevel) {
            List<UUID> wolves = readSummonedWolves(minion);
            wolves.addAll(summonWolves(serverLevel, minion, minion, WOLF_COUNT, false));
            saveSummonedWolves(minion, wolves);
        }
    }

    @Override
    public @NotNull BonusTrigger getSyncedBonusTrigger() {
        return BonusTrigger.ON_TICK;
    }

    @Override
    public void applySyncedEffect(@NotNull AbstractMinion minion) {
        if (!(minion.level() instanceof ServerLevel serverLevel)
                || !minion.isAlive()
                || minion.tickCount == 0
                || minion.tickCount % REFILL_INTERVAL != 0) {
            return;
        }

        List<UUID> wolves = readSummonedWolves(minion);
        boolean pruned = wolves.removeIf(wolfId ->
                !(serverLevel.getEntityInAnyDimension(wolfId) instanceof SkeletonWolf wolf && wolf.isAlive()));

        int missing = WOLF_COUNT - wolves.size();
        boolean refill = missing > 0 && minion.getRandom().nextFloat() < REFILL_CHANCE;
        if (refill) {
            wolves.addAll(summonWolves(serverLevel, minion, minion, missing, false));
        }

        if (pruned || refill) {
            saveSummonedWolves(minion, wolves);
        }
    }

    @Override
    public void onMinionRemoved(@NotNull AbstractMinion minion) {
        if (!(minion.level() instanceof ServerLevel serverLevel)) return;

        List<UUID> wolves = readSummonedWolves(minion);
        for (UUID wolfId : List.copyOf(wolves)) {
            Entity entity = serverLevel.getEntityInAnyDimension(wolfId);
            if (entity instanceof SkeletonWolf wolf) {
                wolf.spawnSoulFlames((ServerLevel) wolf.level());
                wolf.discard();
            }
            wolves.remove(wolfId);
            saveSummonedWolves(minion, wolves);
        }
    }
}