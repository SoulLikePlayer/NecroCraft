package net.necrocraft.world.entity.monster.phantom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

public class Mirage extends Phantom {

    private static final EntityDataAccessor<@NotNull Boolean> DATA_ILLUSION =
            SynchedEntityData.defineId(Mirage.class, EntityDataSerializers.BOOLEAN);

    private static final BlockParticleOption DUST =
            new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());

    private static final int ILLUSIONS_PER_WAVE = 3;
    private static final int MAX_ILLUSIONS = 6;
    private static final int WAVE_COOLDOWN = 200;
    private static final int ILLUSION_LIFETIME = 300;
    private static final int LOST_TARGET_GRACE = 20;

    private int waveCooldown = 40;

    private UUID ownerUUID;
    private int lostTargetTicks;

    public Mirage(EntityType<? extends @NotNull Phantom> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttribute() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 16.0D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FLYING_SPEED, 0.6D)
                .add(Attributes.ARMOR, 0.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 0.0D);
    }

    public static boolean checkMirageSpawnRules(EntityType<@NotNull Mirage> type, ServerLevelAccessor level,
                                                EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (!level.getLevel().isBrightOutside()) return false;
        if (!level.canSeeSky(pos)) return false;
        return Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ILLUSION, false);
    }

    public boolean isIllusion() {
        return this.entityData.get(DATA_ILLUSION);
    }

    private void makeIllusion(Mirage owner) {
        this.entityData.set(DATA_ILLUSION, true);
        this.ownerUUID = owner.getUUID();
    }

    @Override
    public boolean shouldBeSaved() {
        return !this.isIllusion() && super.shouldBeSaved();
    }

    @Override
    public boolean doHurtTarget(@NotNull ServerLevel level, @NotNull Entity target) {
        if (this.isIllusion()) {
            return false;
        }
        return super.doHurtTarget(level, target);
    }

    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float amount) {
        if (this.isIllusion()) {
            this.vanish(level);
            return true;
        }
        return super.hurtServer(level, source, amount);
    }

    private void vanish(ServerLevel level) {
        level.sendParticles(DUST, this.getX(), this.getY(0.5D), this.getZ(), 30, 0.4D, 0.4D, 0.4D, 0.05D);
        level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY(0.5D), this.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.02D);
        level.playSound(null, this.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                this.getSoundSource(), 0.8F, 1.2F);
        this.discard();
    }

    private void summonWave(ServerLevel level, LivingEntity target) {
        int existing = this.countMyIllusions(level);
        int toSpawn = Math.min(ILLUSIONS_PER_WAVE, MAX_ILLUSIONS - existing);

        for (int i = 0; i < toSpawn; i++) {
            if (!(this.getType().create(level, EntitySpawnReason.MOB_SUMMONED) instanceof Mirage fake)) {
                return;
            }
            double angle = this.random.nextDouble() * Math.PI * 2;
            double radius = 2.0D + this.random.nextDouble() * 2.0D;
            double x = this.getX() + Math.cos(angle) * radius;
            double y = this.getY() + this.random.nextDouble() * 2.0D - 1.0D;
            double z = this.getZ() + Math.sin(angle) * radius;

            fake.snapTo(x, y, z, this.getYRot(), 0.0F);
            fake.snapTo(x, y, z, this.getYRot(), 0.0F);
            fake.finalizeSpawn(level, level.getCurrentDifficultyAt(fake.blockPosition()),
                    EntitySpawnReason.MOB_SUMMONED, null);
            int size = Math.max(0, this.getPhantomSize() + this.random.nextInt(7) - 2);
            fake.setPhantomSize(size);
            fake.makeIllusion(this);
            fake.setTarget(target);
            level.addFreshEntity(fake);

            level.sendParticles(DUST, x, y, z, 15, 0.3D, 0.3D, 0.3D, 0.03D);
        }
        if (toSpawn > 0) {
            level.playSound(null, this.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                    this.getSoundSource(), 1.0F, 0.8F);
        }
    }

    private int countMyIllusions(ServerLevel level) {
        List<Mirage> list = level.getEntitiesOfClass(Mirage.class,
                this.getBoundingBox().inflate(64.0D),
                m -> m.isIllusion() && this.getUUID().equals(m.ownerUUID));
        return list.size();
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level() instanceof ServerLevel level) {
            if (this.isIllusion()) {
                this.tickIllusion(level);
            } else {
                this.tickReal(level);
            }
            return;
        }

        float anim = Mth.cos((this.getUniqueFlapTickOffset() + this.tickCount) * 7.448451F * ((float) Math.PI / 180F) + (float) Math.PI);

        float width = this.getBbWidth() * 1.48F;
        float c = Mth.cos(this.getYRot() * ((float) Math.PI / 180F)) * width;
        float s = Mth.sin(this.getYRot() * ((float) Math.PI / 180F)) * width;
        float h = (0.3F + anim * 0.45F) * this.getBbHeight() * 2.5F;

        this.level().addParticle(DUST, this.getX() + c, this.getY() + h, this.getZ() + s, 0.0D, 0.0D, 0.0D);
        this.level().addParticle(DUST, this.getX() - c, this.getY() + h, this.getZ() - s, 0.0D, 0.0D, 0.0D);
    }

    private void tickReal(ServerLevel level) {
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            this.waveCooldown = Math.min(this.waveCooldown, 40);
            return;
        }
        if (--this.waveCooldown <= 0) {
            this.summonWave(level, target);
            this.waveCooldown = WAVE_COOLDOWN;
        }
    }

    private void tickIllusion(ServerLevel level) {
        LivingEntity currentTarget = this.getTarget();
        if (currentTarget != null && this.getBoundingBox().inflate(0.2D).intersects(currentTarget.getBoundingBox())) {
            this.vanish(level);
            return;
        }

        if (this.tickCount > ILLUSION_LIFETIME) {
            this.vanish(level);
            return;
        }
        if (this.tickCount % 10 != 0) return;

        Entity ownerEntity = this.ownerUUID == null ? null : level.getEntity(this.ownerUUID);
        if (!(ownerEntity instanceof Mirage owner) || !owner.isAlive()) {
            this.vanish(level);
            return;
        }

        LivingEntity ownerTarget = owner.getTarget();
        if (ownerTarget == null || !ownerTarget.isAlive()) {
            this.lostTargetTicks += 10;
            if (this.lostTargetTicks >= LOST_TARGET_GRACE) {
                this.vanish(level);
            }
        } else {
            this.lostTargetTicks = 0;
            this.setTarget(ownerTarget);
        }
    }
}