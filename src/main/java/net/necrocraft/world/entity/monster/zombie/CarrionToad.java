package net.necrocraft.world.entity.monster.zombie;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.sounds.ModSounds;
import org.jetbrains.annotations.NotNull;

public class CarrionToad extends Monster {

    public static final int IDLE = 0, WINDUP = 1, EXTEND = 2, PULL = 3, RETRACT = 4;

    public static final float TONGUE_SPEED = 0.9F;
    public static final int RETRACT_TICKS = 5;

    private static final EntityDataAccessor<@NotNull Integer> TONGUE_TARGET =
            SynchedEntityData.defineId(CarrionToad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<@NotNull Integer> TONGUE_STATE =
            SynchedEntityData.defineId(CarrionToad.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<@NotNull Boolean> SINGING =
            SynchedEntityData.defineId(CarrionToad.class, EntityDataSerializers.BOOLEAN);

    private static final int SONG_TICKS = 128;
    private static final float[][] SONG_NOTES = {
            {0.3F, 0.9F}, {1.4F, 0.9F}, {2.5F, 1.4F}, {4.2F, 0.6F}, {4.9F, 1.1F}
    };

    private int songTicks;
    private int songCooldown = 200;
    private int clientSongAge;

    public final AnimationState croakAnimationState = new AnimationState();
    public final AnimationState swimIdleAnimationState = new AnimationState();
    private int clientTongueAge;

    private static final int WINDUP_TICKS = 8;
    private static final int PULL_TICKS = 30;
    private static final int COOLDOWN_TICKS = 100;
    private static final double MIN_RANGE = 3.5;
    private static final double MAX_RANGE = 10.0;
    private static final double BREAK_RANGE = 13.0;
    private static final double PULL_SPEED = 0.42;
    private static final float BREAK_DAMAGE = 6.0F;
    private static final double ALERT_RADIUS = 20.0;

    private int tongueTicks;
    private int cooldown = 40;
    private float damageWhilePulling;

    public CarrionToad(EntityType<? extends @NotNull CarrionToad> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.FOLLOW_RANGE, 20.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    public static boolean checkCarrionToadSpawnRules(EntityType<@NotNull CarrionToad> type, ServerLevelAccessor level,
                                                     EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TONGUE_TARGET, -1);
        builder.define(TONGUE_STATE, IDLE);
        builder.define(SINGING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new ToadBiteGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this, AbstractSkeleton.class, Zombie.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
    }

    public int getTongueTargetId() {
        return entityData.get(TONGUE_TARGET);
    }

    public int getTongueState() {
        return entityData.get(TONGUE_STATE);
    }

    public float getClientTongueAge(float partialTick) {
        return clientTongueAge + partialTick;
    }

    public boolean isSinging() {
        return entityData.get(SINGING);
    }

    public float getSongTime(float partialTick) {
        return isSinging() ? (clientSongAge + partialTick) / 20.0F : -1.0F;
    }

    public static float songPulse(float time) {
        for (float[] note : SONG_NOTES) {
            float progress = (time - note[0]) / note[1];
            if (progress >= 0.0F && progress <= 1.0F) {
                return Mth.sin(progress * Mth.PI);
            }
        }
        return 0.0F;
    }

    private void tickSong(ServerLevel level) {
        boolean calm = getTarget() == null && getTongueState() == IDLE && !isInWater() && hurtTime == 0;

        if (isSinging()) {
            getNavigation().stop();
            if (!calm || ++songTicks >= SONG_TICKS) {
                entityData.set(SINGING, false);
                songCooldown = 600 + random.nextInt(1200);
            }
            return;
        }

        if (songCooldown > 0) {
            songCooldown--;
            return;
        }
        if (calm && onGround() && level.isDarkOutside()) {
            songTicks = 0;
            entityData.set(SINGING, true);
            getNavigation().stop();
            playSound(ModSounds.CARRION_TOAD_SONG.get(), 2.0F, 1.0F);
        }
    }

    private void setTongueState(int state) {
        entityData.set(TONGUE_STATE, state);
        tongueTicks = 0;
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (TONGUE_STATE.equals(key)) clientTongueAge = 0;
        if (SINGING.equals(key)) clientSongAge = 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            clientTongueAge++;
            clientSongAge++;
            swimIdleAnimationState.animateWhen(isInWater() && !walkAnimation.isMoving(), tickCount);
        }
    }

    @Override
    public void playAmbientSound() {
        if (isSinging()) return;
        super.playAmbientSound();
        level().broadcastEntityEvent(this, (byte) 4);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) {
            croakAnimationState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level && isAlive() && !isNoAi()) {
            tickSong(level);
            tickTongue(level);
        }
    }

    private void tickTongue(ServerLevel level) {
        int state = getTongueState();
        if (state == IDLE) {
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            LivingEntity target = getTarget();
            if (target != null && canGrab(target)) {
                entityData.set(TONGUE_TARGET, target.getId());
                setTongueState(WINDUP);
                damageWhilePulling = 0;
                getNavigation().stop();
                playSound(ModSounds.CARRION_TOAD_AMBIENT.get(), 1.6F, 1.0F);
                level.broadcastEntityEvent(this, (byte) 4);
            }
            return;
        }

        tongueTicks++;
        getNavigation().stop();

        if (state == RETRACT) {
            if (tongueTicks >= RETRACT_TICKS) {
                setTongueState(IDLE);
                entityData.set(TONGUE_TARGET, -1);
            }
            return;
        }

        if (!(level.getEntity(getTongueTargetId()) instanceof LivingEntity victim)
                || !victim.isAlive() || victim.isSpectator() || !canAttack(victim)
                || distanceTo(victim) > BREAK_RANGE || !hasLineOfSight(victim)) {
            releaseTongue();
            return;
        }

        getLookControl().setLookAt(victim, 60.0F, 60.0F);
        faceVictim(victim);

        switch (state) {
            case WINDUP -> {
                if (tongueTicks >= WINDUP_TICKS) {
                    setTongueState(EXTEND);
                    playSound(ModSounds.CARRION_TOAD_TONGUE.get(), 1.5F, 1.0F);
                }
            }
            case EXTEND -> {
                if (tongueTicks * TONGUE_SPEED >= distanceTo(victim)) latch(level, victim);
            }
            case PULL -> pull(level, victim);
        }
    }

    private boolean canGrab(LivingEntity target) {
        double distance = distanceTo(target);
        return onGround() && distance >= MIN_RANGE && distance <= MAX_RANGE && hasLineOfSight(target);
    }

    private void latch(ServerLevel level, LivingEntity victim) {
        if (victim.isBlocking() && isInFrontOf(victim)) {
            playSound(SoundEvents.SHIELD_BLOCK.value(), 1.0F, 1.0F);
            releaseTongue();
            return;
        }
        setTongueState(PULL);
        alertBogged(level, victim);
    }

    private boolean isInFrontOf(LivingEntity victim) {
        Vec3 toToad = position().subtract(victim.position()).multiply(1, 0, 1).normalize();
        return victim.getViewVector(1.0F).multiply(1, 0, 1).normalize().dot(toToad) > 0;
    }

    private void pull(ServerLevel level, LivingEntity victim) {
        Vec3 front = Vec3.directionFromRotation(0.0F, yBodyRot);
        Vec3 mouth = position().add(front.scale(0.6));
        Vec3 offset = mouth.subtract(victim.position());

        if (offset.length() < 1.2) {
            playSound(ModSounds.CARRION_TOAD_EAT.get(), 1.5F, 1.0F);
            doHurtTarget(level, victim);
            releaseTongue();
            return;
        }
        if (tongueTicks >= PULL_TICKS) {
            releaseTongue();
            return;
        }

        Vec3 velocity = offset.normalize().scale(PULL_SPEED);
        double lift = victim.horizontalCollision ? 0.3 : Math.max(velocity.y, 0.08);
        victim.setDeltaMovement(velocity.x, lift, velocity.z);
        victim.hurtMarked = true;
        victim.resetFallDistance();

        if (tongueTicks % 5 == 0) {
            level.sendParticles(ParticleTypes.MYCELIUM,
                    victim.getX(), victim.getY(0.5), victim.getZ(), 6, 0.3, 0.4, 0.3, 0.0);
        }
    }

    private void faceVictim(LivingEntity victim) {
        float yaw = (float) (Math.atan2(victim.getZ() - getZ(), victim.getX() - getX()) * 180 / Math.PI) - 90;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    private void releaseTongue() {
        if (getTongueState() == WINDUP) {
            setTongueState(IDLE);
            entityData.set(TONGUE_TARGET, -1);
        } else {
            setTongueState(RETRACT);
        }
        cooldown = COOLDOWN_TICKS;
    }

    private void alertBogged(ServerLevel level, LivingEntity victim) {
        for (Bogged bogged : level.getEntitiesOfClass(Bogged.class, getBoundingBox().inflate(ALERT_RADIUS),
                b -> b.isAlive() && b.getTarget() == null)) {
            bogged.setTarget(victim);
        }
    }

    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);

        if (hurt && (getTongueState() == EXTEND || getTongueState() == PULL) && !(source.getEntity() instanceof AbstractSkeleton)) {
            damageWhilePulling += amount;
            if (damageWhilePulling >= BREAK_DAMAGE) releaseTongue();
        }
        return hurt;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.CARRION_TOAD_AMBIENT.get();
    }

    @Override
    protected @NotNull SoundEvent getHurtSound(@NotNull DamageSource source) {
        return ModSounds.CARRION_TOAD_HURT.get();
    }

    @Override
    protected @NotNull SoundEvent getDeathSound() {
        return ModSounds.CARRION_TOAD_DEATH.get();
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState state) {
        playSound(ModSounds.CARRION_TOAD_STEP.get(), 0.6F, 1.0F);
    }

    private class ToadBiteGoal extends MeleeAttackGoal {
        ToadBiteGoal() {
            super(CarrionToad.this, 1.0, true);
        }

        @Override
        public boolean canUse() {
            return getTongueState() == IDLE && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return getTongueState() == IDLE && super.canContinueToUse();
        }
    }
}