package net.necrocraft.world.item.bonus.impl.alchemist;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusTrigger;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

public class AlchemistBrainBonusItem extends AbstractBonusItem {
    private static final int THROW_INTERVAL = 40;

    private static final double THROW_RANGE = 10.0D;

    private static final double OWNER_SAFETY_DISTANCE = 5.0D;

    private static final float MIN_MISSING_HEALTH = 4.0F;

    private static final float THROW_VELOCITY = 0.75F;
    private static final float THROW_INACCURACY = 4.0F;

    public AlchemistBrainBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.PASSIVE;
    }

    @Override
    public @NotNull BonusTrigger getBonusTrigger() {
        return BonusTrigger.ON_TICK;
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {
        if (!(minion.level() instanceof ServerLevel level)) {
            return;
        }
        if ((minion.tickCount + minion.getId()) % THROW_INTERVAL != 0) {
            return;
        }

        LivingEntity owner = minion.getOwner();

        if (owner != null && owner.isAlive() && !minion.getNemesis() && canReach(minion, owner)) {
            int slot = findPotionSlot(minion, owner, MobEffectCategory.BENEFICIAL);
            if (slot >= 0) {
                throwPotion(level, minion, slot, owner);
                return;
            }
        }

        LivingEntity target = minion.getTarget();
        if (target == null || !target.isAlive() || !canReach(minion, target)) {
            return;
        }
        boolean ownerSafe = owner == null
                || minion.getNemesis()
                || owner.distanceToSqr(target) > OWNER_SAFETY_DISTANCE * OWNER_SAFETY_DISTANCE;
        if (!ownerSafe) {
            return;
        }

        int slot = findPotionSlot(minion, target, MobEffectCategory.HARMFUL);
        if (slot >= 0) {
            throwPotion(level, minion, slot, target);
        }
    }

    private static boolean canReach(@NotNull AbstractMinion minion, @NotNull LivingEntity entity) {
        return minion.distanceToSqr(entity) <= THROW_RANGE * THROW_RANGE && minion.hasLineOfSight(entity);
    }

    private static int findPotionSlot(@NotNull AbstractMinion minion,
                                      @NotNull LivingEntity recipient,
                                      @NotNull MobEffectCategory wanted) {
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (!stack.is(Items.SPLASH_POTION) && !stack.is(Items.LINGERING_POTION)) {
                continue;
            }
            PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
            if (contents != null && isWorthThrowing(contents, recipient, wanted)) {
                return slot;
            }
        }
        return -1;
    }

    private static boolean isWorthThrowing(@NotNull PotionContents contents,
                                           @NotNull LivingEntity recipient,
                                           @NotNull MobEffectCategory wanted) {
        boolean useful = false;
        for (MobEffectInstance instance : contents.getAllEffects()) {
            MobEffectCategory category = effectiveCategory(instance, recipient);
            if (category == MobEffectCategory.NEUTRAL) {
                continue;
            }
            if (category != wanted) {
                return false;
            }
            if (isUsefulNow(instance, recipient, wanted)) {
                useful = true;
            }
        }
        return useful;
    }

    private static @NotNull MobEffectCategory effectiveCategory(@NotNull MobEffectInstance instance,
                                                                @NotNull LivingEntity recipient) {
        MobEffect effect = instance.getEffect().value();
        MobEffectCategory category = effect.getCategory();
        if (effect.isInstantaneous() && recipient.is(EntityTypeTags.INVERTED_HEALING_AND_HARM)) {
            return switch (category) {
                case BENEFICIAL -> MobEffectCategory.HARMFUL;
                case HARMFUL -> MobEffectCategory.BENEFICIAL;
                default -> category;
            };
        }
        return category;
    }

    private static boolean isUsefulNow(@NotNull MobEffectInstance instance,
                                       @NotNull LivingEntity recipient,
                                       @NotNull MobEffectCategory wanted) {
        if (instance.getEffect().value().isInstantaneous()) {
            return wanted == MobEffectCategory.HARMFUL
                    || recipient.getMaxHealth() - recipient.getHealth() >= MIN_MISSING_HEALTH;
        }
        return recipient.canBeAffected(instance) && !recipient.hasEffect(instance.getEffect());
    }

    private static void throwPotion(@NotNull ServerLevel level,
                                    @NotNull AbstractMinion minion,
                                    int slot,
                                    @NotNull LivingEntity recipient) {
        ItemStack potion = minion.removeItem(slot, 1);
        if (potion.isEmpty()) {
            return;
        }

        minion.getLookControl().setLookAt(recipient, 30.0F, 30.0F);
        minion.swing(InteractionHand.MAIN_HAND);

        Vec3 motion = recipient.getDeltaMovement();
        double dx = recipient.getX() + motion.x - minion.getX();
        double dy = recipient.getEyeY() - 1.1F - minion.getY();
        double dz = recipient.getZ() + motion.z - minion.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        boolean lingering = potion.is(Items.LINGERING_POTION);
        if (lingering) {
            Projectile.spawnProjectileUsingShoot(ThrownLingeringPotion::new, level, potion, minion,
                    dx, dy + horizontal * 0.2D, dz, THROW_VELOCITY, THROW_INACCURACY);
        } else {
            Projectile.spawnProjectileUsingShoot(ThrownSplashPotion::new, level, potion, minion,
                    dx, dy + horizontal * 0.2D, dz, THROW_VELOCITY, THROW_INACCURACY);
        }

        level.playSound(null, minion.getX(), minion.getY(), minion.getZ(),
                lingering ? SoundEvents.LINGERING_POTION_THROW : SoundEvents.SPLASH_POTION_THROW,
                minion.getSoundSource(), 0.5F,
                0.4F / (minion.getRandom().nextFloat() * 0.4F + 0.8F));
    }
}