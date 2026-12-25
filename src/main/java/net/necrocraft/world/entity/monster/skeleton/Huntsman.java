package net.necrocraft.world.entity.monster.skeleton;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.necrocraft.world.entity.ModEntity;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;


public class Huntsman extends AbstractSkeleton {
    private static final float MOUNTED_CHANCE = 0.2F;

    public Huntsman(EntityType<? extends @NotNull Huntsman> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttribute() {
        return Skeleton.createAttributes();
    }

    public static boolean checkHuntsmanSpawnRules(EntityType<Huntsman> type, ServerLevelAccessor level,
                                                  EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL
                && level.getBrightness(LightLayer.BLOCK, pos) == 0
                && Monster.checkMobSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.removeAllGoals(goal -> goal instanceof AvoidEntityGoal);

        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Wolf.class, true));
    }

    @Override
    protected @NotNull SoundEvent getStepSound() {
        return SoundEvents.SKELETON_STEP;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level,
                                                  @NotNull DifficultyInstance difficulty,
                                                  @NotNull EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);

        int pack = 2 + this.random.nextInt(2);
        for (int i = 0; i < pack; i++) {
            SkeletonWolf wolf = ModEntity.SKELETON_WOLF.get()
                    .create(level.getLevel(), EntitySpawnReason.MOB_SUMMONED);
            if (wolf == null) continue;
            wolf.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
            wolf.finalizeSpawn(level, difficulty, EntitySpawnReason.MOB_SUMMONED, null);
            wolf.setMaster(this);
            level.addFreshEntity(wolf);
        }

        if(this.random.nextFloat() < MOUNTED_CHANCE){
            this.mountSkeletonHorse(level, difficulty);
        }

        return result;
    }

    private void mountSkeletonHorse(ServerLevelAccessor level, DifficultyInstance difficulty){
        SkeletonHorse horse = EntityTypes.SKELETON_HORSE
                .create(level.getLevel(), EntitySpawnReason.JOCKEY);

        if (horse == null) return;
        horse.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0f);
        horse.finalizeSpawn(level, difficulty, EntitySpawnReason.JOCKEY, null);
        horse.setTamed(true);
        this.startRiding(horse);
        level.addFreshEntity(horse);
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
}