package net.necrocraft.world.entity.monster.skeleton;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.tags.ModEntityTags;
import net.necrocraft.world.entity.monster.SculkUndead;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.function.BiConsumer;

public class Echoing extends AbstractSkeleton implements VibrationSystem, SculkUndead {

    private static final int TARGET_MEMORY = 100;
    private static final int SEARCH_MEMORY = 300;

    private static final int SONIC_COOLDOWN = 160;
    private static final int SONIC_CHARGE_TIME = 34;
    private static final double SONIC_RANGE = 16.0D;
    private static final float SONIC_DAMAGE = 5.0F;

    private final DynamicGameEventListener<@NotNull Listener> dynamicVibrationListener =
            new DynamicGameEventListener<>(new VibrationSystem.Listener(this));
    private final VibrationSystem.Data vibrationData = new VibrationSystem.Data();
    private final VibrationSystem.User vibrationUser = new EchoingVibrationUser();

    private @Nullable BlockPos lastHeardPos;
    private int lastHeardTick;
    private int targetHeardTick;

    private int sonicChargeTicks;
    private int lastSonicTick = -SONIC_COOLDOWN;

    public Echoing(EntityType<? extends @NotNull AbstractSkeleton> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.removeAllGoals(goal -> true);
        this.goalSelector.removeAllGoals(goal ->
                goal instanceof LookAtPlayerGoal
                        || goal instanceof RestrictSunGoal
                        || goal instanceof FleeSunGoal);
    }

    @Override
    public VibrationSystem.@NotNull Data getVibrationData() {
        return this.vibrationData;
    }

    @Override
    public VibrationSystem.@NotNull User getVibrationUser() {
        return this.vibrationUser;
    }

    @Override
    public void updateDynamicGameEventListener(@NotNull BiConsumer<DynamicGameEventListener<?>, ServerLevel> consumer) {
        if (this.level() instanceof ServerLevel serverLevel) {
            consumer.accept(this.dynamicVibrationListener, serverLevel);
        }
    }

    private static boolean isFriendlyWarden(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }
        if (entity.is(ModEntityTags.FRIENDLY_WARDEN)) {
            return true;
        }
        return entity instanceof Projectile projectile
                && projectile.getOwner() != null
                && projectile.getOwner().is(ModEntityTags.FRIENDLY_WARDEN);
    }

    @Override
    public boolean dampensVibrations() {
        return true;
    }

    @Override
    public boolean canBeAffected(@NotNull MobEffectInstance effect) {
        if (effect.is(MobEffects.DARKNESS) || effect.is(MobEffects.BLINDNESS)) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    private void hear(ServerLevel level, BlockPos pos, @Nullable Entity source, @Nullable Entity projectileOwner) {
        this.lastHeardPos = pos;
        this.lastHeardTick = this.tickCount;

        Entity culprit = projectileOwner != null ? projectileOwner : source;
        if (culprit instanceof LivingEntity living
                && !isFriendlyWarden(living)
                && living.isAlive()
                && this.canAttack(living)) {
            if (this.getTarget() != living) {
                level.playSound(null, this.blockPosition(), SoundEvents.SCULK_CLICKING,
                        this.getSoundSource(), 1.0F, 0.7F);
                this.setTarget(living);
            }
            this.targetHeardTick = this.tickCount;
        }
    }

    @Override
    public void receiveAlert(ServerLevel level, BlockPos pos, @Nullable LivingEntity target) {
        this.lastHeardPos = pos;
        this.lastHeardTick = this.tickCount;
        if (target != null && this.getTarget() == null
                && target.isAlive() && !isFriendlyWarden(target) && this.canAttack(target)) {
            this.setTarget(target);
            this.targetHeardTick = this.tickCount;
        }
    }

    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && source.getEntity() instanceof LivingEntity attacker && !isFriendlyWarden(attacker)) {
            this.hear(level, attacker.blockPosition(), attacker, null);
        }
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            VibrationSystem.Ticker.tick(level, this.vibrationData, this.vibrationUser);
            this.tickHearing(level);
            this.tickSonicPulse(level);
        }
    }

    private void tickHearing(ServerLevel level) {
        if (this.getTarget() != null && this.tickCount - this.targetHeardTick > TARGET_MEMORY) {
            this.setTarget(null);
        }

        if (this.getTarget() == null && this.lastHeardPos != null) {
            if (this.tickCount - this.lastHeardTick > SEARCH_MEMORY) {
                this.lastHeardPos = null;
            } else {
                Vec3 spot = Vec3.atBottomCenterOf(this.lastHeardPos);
                if (this.distanceToSqr(spot) < 4.0D) {
                    this.lastHeardPos = null;
                } else if (this.getNavigation().isDone() || this.tickCount % 20 == 0) {
                    this.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0D);
                }
            }
        }

        if (this.tickCount % 40 == 0 && (this.getTarget() != null || this.lastHeardPos != null)) {
            level.playSound(null, this.blockPosition(), SoundEvents.SCULK_CLICKING,
                    this.getSoundSource(), 0.6F, 1.2F);
            level.sendParticles(ParticleTypes.SCULK_SOUL,
                    this.getX(), this.getEyeY(), this.getZ(), 3, 0.2D, 0.1D, 0.2D, 0.01D);
        }
    }

    private void tickSonicPulse(ServerLevel level) {
        LivingEntity target = this.getTarget();

        if (this.sonicChargeTicks > 0) {
            this.getNavigation().stop();
            if (target != null) {
                this.getLookControl().setLookAt(target);
            }
            if (--this.sonicChargeTicks == 0) {
                this.lastSonicTick = this.tickCount;
                if (target != null && target.isAlive()
                        && this.distanceToSqr(target) <= SONIC_RANGE * SONIC_RANGE) {
                    this.fireSonicPulse(level, target);
                }
            }
            return;
        }

        if (target == null
                || this.tickCount - this.lastSonicTick < SONIC_COOLDOWN
                || this.hasLineOfSight(target)
                || this.distanceToSqr(target) > SONIC_RANGE * SONIC_RANGE) {
            return;
        }

        this.sonicChargeTicks = SONIC_CHARGE_TIME;
        level.playSound(null, this.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE,
                this.getSoundSource(), 1.5F, 1.3F);
    }

    private void fireSonicPulse(ServerLevel level, LivingEntity target) {
        Vec3 start = this.getEyePosition();
        Vec3 delta = target.getEyePosition().subtract(start);
        Vec3 dir = delta.normalize();
        int steps = Mth.floor(delta.length()) + 3;

        for (int i = 1; i < steps; i++) {
            Vec3 p = start.add(dir.scale(i));
            level.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.playSound(null, this.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM,
                this.getSoundSource(), 2.0F, 1.4F);

        if (target.hurtServer(level, level.damageSources().sonicBoom(this), SONIC_DAMAGE)) {
            double resist = 1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            double horizontal = 1.0D * resist;
            double vertical = 0.3D * resist;
            target.push(dir.x * horizontal, dir.y * vertical, dir.z * horizontal);
        }
    }

    private class EchoingVibrationUser implements VibrationSystem.User {
        private final PositionSource positionSource =
                new EntityPositionSource(Echoing.this, Echoing.this.getEyeHeight());

        @Override
        public int getListenerRadius() {
            return 16;
        }

        @Override
        public @NotNull PositionSource getPositionSource() {
            return this.positionSource;
        }

        @Override
        public boolean canReceiveVibration(@NotNull ServerLevel level, @NotNull BlockPos pos,
                                           @NotNull Holder<@NotNull GameEvent> event, GameEvent.@NotNull Context context) {
            if (Echoing.this.isNoAi() || Echoing.this.isDeadOrDying()) {
                return false;
            }
            if (isFriendlyWarden(context.sourceEntity())) {
                return false;
            }
            return level.getWorldBorder().isWithinBounds(pos);
        }

        @Override
        public void onReceiveVibration(@NotNull ServerLevel level, @NotNull BlockPos pos,
                                       @NotNull Holder<@NotNull GameEvent> event, @Nullable Entity source,
                                       @Nullable Entity projectileOwner, float receivingDistance) {
            Echoing.this.hear(level, pos, source, projectileOwner);
        }
    }

    @Override
    protected @NotNull AbstractArrow getArrow(@NotNull ItemStack projectile, float power, @Nullable ItemStack firingWeapon) {
        AbstractArrow arrow = super.getArrow(projectile, power, firingWeapon);
        if (arrow instanceof Arrow arrow2) {
            arrow2.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 600));
        }
        return arrow;
    }

    public static AttributeSupplier.@NotNull Builder createAttributes() {
        return AbstractSkeleton.createAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected @NotNull SoundEvent getHurtSound(@NotNull DamageSource source) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected @NotNull SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }

    @Override
    protected @NotNull SoundEvent getStepSound() {
        return SoundEvents.SKELETON_STEP;
    }

    @Override
    protected int getHardAttackInterval() {
        return 50;
    }

    @Override
    protected int getAttackInterval() {
        return 70;
    }

    @Override
    public boolean canAttack(@NotNull LivingEntity target) {
        if (target.is(ModEntityTags.FRIENDLY_WARDEN)) {
            return false;
        }
        return super.canAttack(target);
    }
}