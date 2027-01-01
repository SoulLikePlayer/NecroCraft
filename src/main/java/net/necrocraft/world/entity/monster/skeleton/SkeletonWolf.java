package net.necrocraft.world.entity.monster.skeleton;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.necrocraft.sounds.ModSounds;
import net.necrocraft.world.entity.monster.AbstractSummonedMonster;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SkeletonWolf extends AbstractSummonedMonster {

    public SkeletonWolf(EntityType<? extends @NotNull SkeletonWolf> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.@NotNull Builder createAttributes() {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.38D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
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
    protected void spawnVanishEffects(@NotNull ServerLevel level) {
        this.spawnSoulFlames(level);
        this.playSound(ModSounds.SKELETON_WOLF_HOWL.get(), 1.0F,
                0.9F + this.random.nextFloat() * 0.2F);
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
    public void setTarget(@Nullable LivingEntity target) {
        boolean newTarget = target != null && this.getTarget() == null;
        super.setTarget(target);
        if (newTarget && this.getTarget() != null && !this.level().isClientSide()) {
            this.playSound(ModSounds.SKELETON_WOLF_GROWL.get(), 0.8F, this.getVoicePitch());
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SKELETON_WOLF_AMBIENT.get();
    }

    @Override
    protected @NotNull SoundEvent getHurtSound(@NotNull DamageSource source) {
        return ModSounds.SKELETON_WOLF_HURT.get();
    }

    @Override
    protected @NotNull SoundEvent getDeathSound() {
        return ModSounds.SKELETON_WOLF_DEATH.get();
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState state) {
        this.playSound(ModSounds.SKELETON_WOLF_STEP.get(), 0.25F, 0.95F + this.random.nextFloat() * 0.1F);
    }
}