package net.necrocraft.world.entity.monster.skeleton;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;

public class SkeletonWolf extends Monster implements OwnableEntity {

    private static final int PERMANENT = -1;

    private @Nullable EntityReference<LivingEntity> owner;
    private boolean wild = true;

    private int lifetime = PERMANENT;

    public SkeletonWolf(EntityType<? extends @NotNull SkeletonWolf> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.@NotNull Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.38D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    public void setMaster(LivingEntity master) {
        this.owner = EntityReference.of(master);
        this.wild = master instanceof Huntsman;
    }

    public void setLifetime(int ticks) {
        this.lifetime = ticks;
    }

    public void spawnSoulFlames(@NotNull ServerLevel level) {
        double x = this.getX();
        double y = this.getY(0.5D);
        double z = this.getZ();
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 40, 0.3D, 0.4D, 0.3D, 0.03D);
        level.sendParticles(ParticleTypes.SOUL, x, y, z, 6, 0.2D, 0.3D, 0.2D, 0.02D);
        this.playSound(SoundEvents.FIRECHARGE_USE, 0.5F, 0.8F);
    }

    @Override
    public void die(@NotNull DamageSource source) {
        if (this.lifetime != PERMANENT && this.level() instanceof ServerLevel serverLevel) {
            this.spawnSoulFlames(serverLevel);
        }
        super.die(source);
    }

    @Override
    public @Nullable EntityReference<LivingEntity> getOwnerReference() {
        return this.owner;
    }

    private @Nullable LivingEntity getMaster() {
        LivingEntity master = this.getOwner();
        return master != null && master.isAlive() ? master : null;
    }

    private boolean isAlly(Entity other) {
        if (this.wild) {
            return other instanceof Huntsman || (other instanceof SkeletonWolf wolf && wolf.wild);
        }
        if (this.owner == null) return false;
        if (other.getUUID().equals(this.owner.getUUID())) return true;

        return other instanceof OwnableEntity pet
                && pet.getOwnerReference() != null
                && pet.getOwnerReference().getUUID().equals(this.owner.getUUID());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.4F));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(4, new FollowMasterGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected void customServerAiStep(@NotNull ServerLevel level) {
        super.customServerAiStep(level);

        if (this.lifetime != PERMANENT && --this.lifetime <= 0) {
            this.spawnSoulFlames(level);
            this.discard();
            return;
        }

        LivingEntity master = this.getMaster();
        if (master == null) return;

        LivingEntity prey = this.findPrey(master);
        if (prey != null && prey.isAlive() && this.canAttack(prey)) {
            this.setTarget(prey);
        } else if (master instanceof Mob) {
            this.setTarget(null);
        }
    }

    private @Nullable LivingEntity findPrey(LivingEntity master) {
        if (master instanceof Mob mob) return mob.getTarget();

        if (master.tickCount - master.getLastHurtMobTimestamp() < 200) {
            LivingEntity victim = master.getLastHurtMob();
            if (victim != null && victim.isAlive()) return victim;
        }
        return master.getLastHurtByMob();
    }

    @Override
    public boolean canAttack(@NotNull LivingEntity target) {
        return !this.isAlly(target) && super.canAttack(target);
    }

    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker != null && this.isAlly(attacker)) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected boolean shouldDropLoot(@NotNull ServerLevel level) {
        return this.wild && super.shouldDropLoot(level);
    }

    @Override
    public boolean shouldDropExperience() {
        return this.wild && super.shouldDropExperience();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return this.wild && this.getMaster() == null;
    }

    @Override
    protected void addAdditionalSaveData(@NotNull ValueOutput output) {
        super.addAdditionalSaveData(output);
        EntityReference.store(this.owner, output, "Owner");
        output.putBoolean("Wild", this.wild);
        output.putInt("Lifetime", this.lifetime);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull ValueInput input) {
        super.readAdditionalSaveData(input);
        this.owner = EntityReference.read(input, "Owner");
        this.wild = input.getBooleanOr("Wild", true);
        this.lifetime = input.getIntOr("Lifetime", PERMANENT);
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
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState state) {
        this.playSound(SoundEvents.SKELETON_STEP, 0.15F, 1.3F);
    }

    private class FollowMasterGoal extends Goal {
        FollowMasterGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity master = getMaster();
            return master != null && getTarget() == null && distanceToSqr(master) > 36.0D;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity master = getMaster();
            return master != null && getTarget() == null && distanceToSqr(master) > 9.0D;
        }

        @Override
        public void tick() {
            LivingEntity master = getMaster();
            if (master == null) return;

            if (!wild && distanceToSqr(master) > 576.0D && master.onGround()) {
                teleportTo(master.getX(), master.getY(), master.getZ());
            } else if (getNavigation().isDone() || tickCount % 10 == 0) {
                getNavigation().moveTo(master, 1.0D);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}