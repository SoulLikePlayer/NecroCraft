package net.necrocraft.world.entity.monster.skeleton;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.Stray;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.sounds.ModSounds;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.monster.AbstractSummonedMonster;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class RimeBreaker extends AbstractSummonedMonster {

    private static final int IDLE = 0, WINDUP = 1, CHARGE = 2, STUNNED = 3;
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(RimeBreaker.class, EntityDataSerializers.INT);

    private static final int WINDUP_TICKS = 20;
    private static final int CHARGE_TICKS = 30;
    private static final int SUMMON_CHARGE_TICKS = 200;
    private static final int STUN_TICKS = 50;
    private static final int COOLDOWN_TICKS = 120;
    private static final double CHARGE_SPEED = 0.7;
    private static final float CHARGE_DAMAGE = 10.0F;
    private static final float STUN_DAMAGE_MULTIPLIER = 1.5F;
    private static final int STUN_STAR_COUNT = 3;
    private static final double STUN_STAR_RADIUS = 0.7;
    private static final double STUN_STAR_FORWARD = 1.1;
    private static final double STUN_STAR_HEIGHT = 2.8;

    private final Set<UUID> alreadyHit = new HashSet<>();
    private Vec3 chargeDirection = Vec3.ZERO;
    private int phaseTicks;
    private int cooldown;

    public RimeBreaker(EntityType<? extends RimeBreaker> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static boolean checkRimeBreakerSpawnRules(EntityType<@NotNull RimeBreaker> type, ServerLevelAccessor level,
                                                     EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        BlockPos above = pos;
        do {
            above = above.above();
        } while (level.getBlockState(above).is(Blocks.POWDER_SNOW));

        return Monster.checkMonsterSpawnRules(type, level, reason, pos, random)
                && (EntitySpawnReason.isSpawner(reason) || level.canSeeSky(above.below()));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, IDLE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new RimeMeleeGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));

        targetSelector.addGoal(1, new HurtByTargetGoal(this, AbstractSkeleton.class, Zombie.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getPhase() {
        return entityData.get(PHASE);
    }

    public int getPhaseTicks() {
        return phaseTicks;
    }

    public boolean canBeMounted() {
        return isAlive() && !isSummoned() && !isVehicle() && getPhase() != CHARGE;
    }

    private void setPhase(int phase) {
        entityData.set(PHASE, phase);
        phaseTicks = 0;
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key)) phaseTicks = 0;
    }

    public void summon(LivingEntity owner, Vec3 direction) {
        setMaster(owner);
        setInvulnerable(true);
        startCharge(direction);
    }

    private void startCharge(Vec3 direction) {
        chargeDirection = new Vec3(direction.x, 0, direction.z).normalize();
        alreadyHit.clear();
        setPhase(CHARGE);
        playSound(ModSounds.RIME_BREAKER_CHARGE.get(), 1.2F, 1.0F);
    }

    @Override
    public void aiStep() {
        if (level() instanceof ServerLevel level && isAlive()) {
            tickPhase(level);
        }
        super.aiStep();
        if (level().isClientSide()) {
            phaseTicks++;
        } else if (getPhase() == CHARGE) {
            float yaw = (float) (Math.atan2(chargeDirection.z, chargeDirection.x) * 180 / Math.PI) - 90;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
        }
    }

    private void tickPhase(ServerLevel level) {
        phaseTicks++;
        if (cooldown > 0) cooldown--;
        LivingEntity target = getTarget();

        switch (getPhase()) {
            case IDLE -> {
                if (cooldown == 0 && target != null && onGround() && hasLineOfSight(target)) {
                    double distance = distanceTo(target);
                    if (distance > 5 && distance < 16) {
                        setPhase(WINDUP);
                        playSound(ModSounds.RIME_BREAKER_ROAR.get(), 1.5F, 1.0F);
                    }
                }
            }
            case WINDUP -> {
                getNavigation().stop();
                if (target == null) {
                    setPhase(IDLE);
                } else {
                    getLookControl().setLookAt(target, 30.0F, 30.0F);
                    if (phaseTicks % 10 == 4) playSound(ModSounds.RIME_BREAKER_SCRAPE.get(), 1.0F, 1.0F);
                    if (phaseTicks >= WINDUP_TICKS) startCharge(target.position().subtract(position()));
                }
            }
            case CHARGE -> tickCharge(level);
            case STUNNED -> {
                getNavigation().stop();
                if (phaseTicks % 2 == 0) spawnStunParticles(level);
                if (phaseTicks >= STUN_TICKS) setPhase(IDLE);
            }
        }
    }

    private void spawnStunParticles(ServerLevel level) {
        Vec3 head = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(STUN_STAR_FORWARD));
        double y = getY() + STUN_STAR_HEIGHT;

        for (int i = 0; i < STUN_STAR_COUNT; i++) {
            double angle = phaseTicks * 0.3 + i * (Math.PI * 2 / STUN_STAR_COUNT);
            level.sendParticles(ParticleTypes.CRIT,
                    head.x + Math.cos(angle) * STUN_STAR_RADIUS, y, head.z + Math.sin(angle) * STUN_STAR_RADIUS,
                    0, 0.0, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float amount) {
        if (getPhase() == STUNNED) amount *= STUN_DAMAGE_MULTIPLIER;
        return super.hurtServer(level, source, amount);
    }

    private void tickCharge(ServerLevel level) {
        getNavigation().stop();
        boolean hitWall = phaseTicks > 2 && horizontalCollision;
        if (hitWall || phaseTicks >= (isSummoned() ? SUMMON_CHARGE_TICKS : CHARGE_TICKS)) {
            endCharge(level, hitWall);
            return;
        }

        setDeltaMovement(chargeDirection.x * CHARGE_SPEED, getDeltaMovement().y, chargeDirection.z * CHARGE_SPEED);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.3, getZ(), 8, 0.8, 0.2, 0.8, 0.02);

        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(0.4), this::canTrample)) {
            if (!alreadyHit.add(victim.getUUID())) continue;
            if (victim.isBlocking() && !isSummoned()) {
                victim.hurtServer(level, damageSources().mobAttack(this), CHARGE_DAMAGE);
                endCharge(level, true);
                return;
            }
            if (victim.hurtServer(level, damageSources().mobAttack(this), CHARGE_DAMAGE)) {
                playSound(ModSounds.RIME_BREAKER_IMPACT.get(), 1.5F, 1.0F);
                victim.push(chargeDirection.x * 1.6, 0.6, chargeDirection.z * 1.6);
                victim.hurtMarked = true;
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), this);
                victim.setTicksFrozen(victim.getTicksRequiredToFreeze() + 60);
            }
            if (isSummoned() && victim instanceof Player) {
                endCharge(level, true);
                return;
            }
        }
    }

    private boolean canTrample(LivingEntity other) {
        if (other == this || !other.isAlive() || other.isSpectator() || hasPassenger(other)) return false;
        if (other instanceof Player player && player.isCreative()) return false;
        if (isSummoned()) {
            LivingEntity master = getOwner();
            return other != master && !isAlly(other) && !(other instanceof AbstractMinion)
                    && (master == null || !master.isAlliedTo(other));
        }
        return other instanceof AbstractMinion || !other.is(EntityTypeTags.UNDEAD);
    }

    private void endCharge(ServerLevel level, boolean crashed) {
        setDeltaMovement(Vec3.ZERO);
        if (crashed) playSound(ModSounds.RIME_BREAKER_IMPACT.get(), 1.5F, 0.8F);
        if (isSummoned()) {
            vanish(level);
            return;
        }
        cooldown = COOLDOWN_TICKS;
        setPhase(crashed ? STUNNED : IDLE);
        if (crashed) playSound(ModSounds.RIME_BREAKER_STUNNED.get(), 1.0F, 1.0F);
    }

    @Override
    protected void spawnVanishEffects(ServerLevel level) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 120, 1.0, 1.0, 1.0, 0.1);
        playSound(SoundEvents.GLASS_BREAK, 1.5F, 0.6F);
    }

    @Override
    protected boolean isAlly(Entity other) {
        return isSummoned() && isOwnedAlly(other);
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    public boolean shouldBeSaved() {
        return !isSummoned() && super.shouldBeSaved();
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                        @NotNull EntitySpawnReason reason, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        if (reason == EntitySpawnReason.NATURAL && random.nextFloat() < 0.6F) {
            Stray rider = EntityTypes.STRAY.create(level.getLevel(), EntitySpawnReason.JOCKEY);
            if (rider != null) {
                rider.snapTo(getX(), getY(), getZ(), getYRot(), 0.0F);
                rider.finalizeSpawn(level, difficulty, EntitySpawnReason.JOCKEY, null);
                rider.startRiding(this);
                level.addFreshEntity(rider);
            }
        }
        return result;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.RIME_BREAKER_AMBIENT.get();
    }

    @Override
    protected @NotNull SoundEvent getHurtSound(@NotNull DamageSource source) {
        return ModSounds.RIME_BREAKER_HURT.get();
    }

    @Override
    protected @NotNull SoundEvent getDeathSound() {
        return ModSounds.RIME_BREAKER_DEATH.get();
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState block) {
        this.playSound(ModSounds.RIME_BREAKER_STEP.get(), 0.6F, 1.0F);
    }

    private class RimeMeleeGoal extends MeleeAttackGoal {
        RimeMeleeGoal() {
            super(RimeBreaker.this, 1.0, true);
        }

        @Override
        public boolean canUse() {
            return getPhase() == IDLE && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return getPhase() == IDLE && super.canContinueToUse();
        }
    }

    @Override
    public boolean fireImmune() {
        return isSummoned() || super.fireImmune();
    }
}