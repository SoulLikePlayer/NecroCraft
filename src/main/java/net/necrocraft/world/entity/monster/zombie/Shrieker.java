package net.necrocraft.world.entity.monster.zombie;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ShriekParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.tags.ModEntityTags;
import net.necrocraft.world.entity.monster.SculkUndead;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.function.BiConsumer;

public class Shrieker extends Zombie implements VibrationSystem, SculkUndead {
    private static final int TARGET_MEMORY = 100;
    private static final int SEARCH_MEMORY = 300;

    private static final int SHRIEK_COOLDOWN = 400;
    private static final double ALERT_RADIUS = 24.0D;
    private static final double DARKNESS_RADIUS = 16.0D;

    private final DynamicGameEventListener<@NotNull Listener> dynamicVibrationListener =
            new DynamicGameEventListener<>(new VibrationSystem.Listener(this));

    private final VibrationSystem.Data vibrationData = new VibrationSystem.Data();
    private final VibrationSystem.User vibrationUser = new ShriekerVibrationUser();

    private @Nullable BlockPos lastHeardPos;
    private int lastHeardTick;
    private int targetHeardTick;
    private int lastShriekTick = -SHRIEK_COOLDOWN;

    public Shrieker(EntityType<? extends @NotNull Zombie> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.@NotNull Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.FOLLOW_RANGE, 35.0F)
                .add(Attributes.MOVEMENT_SPEED, 0.25F)
                .add(Attributes.ATTACK_DAMAGE, 6.0F)
                .add(Attributes.ARMOR, 4.0F)
                .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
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
                this.tryShriek(level, living);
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

    private void tryShriek(ServerLevel level, LivingEntity target) {
        if (this.tickCount - this.lastShriekTick < SHRIEK_COOLDOWN) {
            return;
        }
        this.lastShriekTick = this.tickCount;

        level.playSound(null, this.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK,
                this.getSoundSource(), 2.0F, 0.8F);
        for (int i = 0; i < 4; i++) {
            level.sendParticles(new ShriekParticleOption(i * 5),
                    this.getX(), this.getEyeY(), this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        MobEffectUtil.addEffectToPlayersAround(level, this, this.position(), DARKNESS_RADIUS,
                new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false), 200);

        this.alertAllies(level, target.blockPosition(), target);
    }

    private void alertAllies(ServerLevel level, BlockPos pos, @Nullable LivingEntity target) {
        AABB area = this.getBoundingBox().inflate(ALERT_RADIUS);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area,
                m -> m != this && m.isAlive() && m instanceof SculkUndead)) {
            ((SculkUndead) mob).receiveAlert(level, pos, target);
        }
    }

    @Override
    public void die(@NotNull DamageSource source) {
        if (this.level() instanceof ServerLevel level) {
            LivingEntity killer = source.getEntity() instanceof LivingEntity l && !isFriendlyWarden(l) ? l : null;
            BlockPos pos = killer != null ? killer.blockPosition() : this.blockPosition();
            level.playSound(null, this.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK,
                    this.getSoundSource(), 1.5F, 0.5F);
            this.alertAllies(level, pos, killer);
        }
        super.die(source);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            VibrationSystem.Ticker.tick(level, this.vibrationData, this.vibrationUser);
            this.tickHearing(level);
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

    private class ShriekerVibrationUser implements VibrationSystem.User {
        private final PositionSource positionSource =
                new EntityPositionSource(Shrieker.this, Shrieker.this.getEyeHeight());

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
            if (Shrieker.this.isNoAi() || Shrieker.this.isDeadOrDying()) {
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
            Shrieker.this.hear(level, pos, source, projectileOwner);
        }
    }

    @Override
    public boolean canAttack(@NotNull LivingEntity target) {
        if (target.is(ModEntityTags.FRIENDLY_WARDEN)) {
            return false;
        }
        return super.canAttack(target);
    }
}