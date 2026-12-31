package net.necrocraft.world.item.equipment.bow;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.core.NecroCraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = NecroCraft.MODID)
public class SculkBowItem extends BowItem {
    private static final String CHARGE_TAG = NecroCraft.MODID + ":sonic_charge";
    private static final String LAST_TAG = NecroCraft.MODID + ":sonic_last";

    private static final int SONIC_COOLDOWN = 160;
    private static final int SONIC_CHARGE_TIME = 34;
    private static final double SONIC_RANGE = 16.0D;
    private static final float MOB_DAMAGE = 5.0F;
    private static final float PLAYER_DAMAGE = 10.0F;

    public SculkBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        int charge = this.getUseDuration(stack, entity) - timeLeft;
        if (entity instanceof Player player
                && getPowerForTime(charge) >= 1.0F
                && isReady(player, level.getGameTime())) {
            if (level instanceof ServerLevel serverLevel) {
                Vec3 start = player.getEyePosition();
                Vec3 end = start.add(player.getLookAngle().scale(SONIC_RANGE));

                LivingEntity target = null;
                double best = Double.MAX_VALUE;
                for (LivingEntity other : serverLevel.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(SONIC_RANGE),
                        e -> e != player && e.isAlive() && !e.isSpectator())) {
                    var hit = other.getBoundingBox().inflate(0.5D).clip(start, end);
                    if (hit.isPresent() && start.distanceToSqr(hit.get()) < best) {
                        best = start.distanceToSqr(hit.get());
                        target = other;
                    }
                }

                fireSonicBoom(serverLevel, player, target,
                        target != null ? target.getEyePosition() : end, PLAYER_DAMAGE);
                player.getPersistentData().putLong(LAST_TAG, level.getGameTime());
                stack.hurtAndBreak(3, player, player.getUsedItemHand().asEquipmentSlot());
            }
            return true;
        }
        return super.releaseUsing(stack, level, entity, timeLeft);
    }

    @SubscribeEvent
    public static void onMobTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob)
                || !(mob.level() instanceof ServerLevel level)
                || !(mob.getMainHandItem().getItem() instanceof SculkBowItem)
                || !mob.isAlive() || mob.isNoAi()) {
            return;
        }

        var data = mob.getPersistentData();
        LivingEntity target = mob.getTarget();
        int charge = data.getIntOr(CHARGE_TAG, 0);

        if (charge > 0) {
            mob.getNavigation().stop();
            if (target != null) {
                mob.getLookControl().setLookAt(target);
            }
            data.putInt(CHARGE_TAG, --charge);
            if (charge == 0) {
                data.putLong(LAST_TAG, level.getGameTime());
                if (target != null && target.isAlive()
                        && mob.distanceToSqr(target) <= SONIC_RANGE * SONIC_RANGE) {
                    fireSonicBoom(level, mob, target, target.getEyePosition(), MOB_DAMAGE);
                }
            }
            return;
        }

        if (target == null
                || !isReady(mob, level.getGameTime())
                || mob.hasLineOfSight(target)
                || mob.distanceToSqr(target) > SONIC_RANGE * SONIC_RANGE) {
            return;
        }

        data.putInt(CHARGE_TAG, SONIC_CHARGE_TIME);
        level.playSound(null, mob.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE,
                mob.getSoundSource(), 1.5F, 1.3F);
    }

    private static boolean isReady(LivingEntity entity, long now) {
        long last = entity.getPersistentData().getLongOr(LAST_TAG, -SONIC_COOLDOWN);
        return now - last >= SONIC_COOLDOWN;
    }

    private static void fireSonicBoom(ServerLevel level, LivingEntity shooter, LivingEntity target,
                                      Vec3 aim, float damage) {
        Vec3 start = shooter.getEyePosition();
        Vec3 delta = aim.subtract(start);
        Vec3 dir = delta.normalize();
        int steps = (int) delta.length() + 3;

        for (int i = 1; i < steps; i++) {
            Vec3 p = start.add(dir.scale(i));
            level.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        SoundSource source = shooter.getSoundSource();
        level.playSound(null, shooter.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, source, 2.0F, 1.4F);

        if (target != null && target.hurtServer(level, level.damageSources().sonicBoom(shooter), damage)) {
            double resist = 1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            target.push(dir.x * resist, dir.y * 0.3D * resist, dir.z * resist);
        }
    }
}