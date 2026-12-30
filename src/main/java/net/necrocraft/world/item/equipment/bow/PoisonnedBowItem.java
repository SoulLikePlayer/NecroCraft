package net.necrocraft.world.item.equipment.bow;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.necrocraft.core.NecroCraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(modid = NecroCraft.MODID)
public class PoisonnedBowItem extends BowItem {
    private static final String ARROW_TAG = NecroCraft.MODID + ":spore_arrow";
    private static final String EXPIRY_TAG = NecroCraft.MODID + ":spore_expiry";
    private static final String SHOOTER_TAG = NecroCraft.MODID + ":spore_shooter";

    private static final int INFECTION_DURATION = 100;
    private static final double BURST_RADIUS = 4.0;

    public PoisonnedBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack projectileStack, ItemStack weaponStack) {
        AbstractArrow result = super.customArrow(arrow, projectileStack, weaponStack);
        if (result.isCritArrow() || !(result.getOwner() instanceof Player)) {
            result.getPersistentData().putBoolean(ARROW_TAG, true);
        }
        return result;
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level)
                || !(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)
                || !arrow.getPersistentData().getBooleanOr(ARROW_TAG, false)) {
            return;
        }
        String shooter = arrow.getOwner() != null ? arrow.getOwner().getStringUUID() : "";
        infect(level, target, shooter);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) {
            return;
        }
        var data = dead.getPersistentData();
        if (level.getGameTime() > data.getLongOr(EXPIRY_TAG, -1L)) {
            return;
        }
        String shooter = data.getStringOr(SHOOTER_TAG, "");
        data.remove(EXPIRY_TAG);

        level.sendParticles(ParticleTypes.WARPED_SPORE,
                dead.getX(), dead.getY(0.5), dead.getZ(), 120, 1.5, 0.8, 1.5, 0.05);
        level.sendParticles(ParticleTypes.ITEM_SLIME,
                dead.getX(), dead.getY(0.5), dead.getZ(), 30, 0.6, 0.4, 0.6, 0.1);
        level.playSound(null, dead.getX(), dead.getY(), dead.getZ(),
                SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.NEUTRAL, 1.0F, 0.7F);

        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class,
                dead.getBoundingBox().inflate(BURST_RADIUS),
                e -> e != dead && e.isAlive() && !isProtected(e, shooter))) {
            infect(level, other, shooter);
        }
    }

    private static void infect(ServerLevel level, LivingEntity target, String shooter) {
        target.getPersistentData().putLong(EXPIRY_TAG, level.getGameTime() + INFECTION_DURATION);
        target.getPersistentData().putString(SHOOTER_TAG, shooter);
        target.addEffect(new MobEffectInstance(MobEffects.POISON, INFECTION_DURATION, 0));
    }

    private static boolean isProtected(LivingEntity entity, String shooter) {
        if (entity.getStringUUID().equals(shooter)) {
            return true;
        }
        return entity instanceof OwnableEntity pet
                && pet.getOwner() != null
                && pet.getOwner().getStringUUID().equals(shooter);
    }
}