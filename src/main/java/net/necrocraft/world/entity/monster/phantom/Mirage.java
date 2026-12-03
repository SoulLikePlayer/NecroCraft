package net.necrocraft.world.entity.monster.phantom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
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
    private static final int SWAP_COOLDOWN = 80;

    private static final double CRUISE_ALTITUDE = 48.0D;
    private static final double SKY_DETECT_RANGE = 96.0D;
    private static final double GROUND_DETECT_RANGE = 64.0D;
    private static final double SKY_HEIGHT = 10.0D;

    private int waveCooldown = 40;
    private int swapCooldown = 0;

    private UUID ownerUUID;
    private int lostTargetTicks;

    public Mirage(EntityType<? extends @NotNull Phantom> type, Level level) {
        super(type, level);
        this.moveControl = new MirageMoveControl(this);
    }

    public static AttributeSupplier.Builder createAttribute() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 16.0D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 96.0D)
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
        boolean hit = super.doHurtTarget(level, target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100));
            if (living.isFallFlying()) {
                living.stopFallFlying();
            }
        }
        return hit;
    }

    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float amount) {
        if (this.isIllusion()) {
            this.vanish(level);
            return true;
        }
        boolean hurt = super.hurtServer(level, source, amount);

        if (hurt && this.isAlive() && this.swapCooldown <= 0 && this.random.nextFloat() < 0.5F) {
            this.swapWithIllusion(level);
        }
        return hurt;
    }

    private void swapWithIllusion(ServerLevel level) {
        List<Mirage> illusions = this.myIllusions(level);
        if (illusions.isEmpty()) return;
        Mirage other = illusions.get(this.random.nextInt(illusions.size()));

        double x = this.getX(), y = this.getY(), z = this.getZ();
        level.sendParticles(DUST, x, y + 0.5D, z, 20, 0.4D, 0.4D, 0.4D, 0.05D);
        level.sendParticles(DUST, other.getX(), other.getY() + 0.5D, other.getZ(), 20, 0.4D, 0.4D, 0.4D, 0.05D);

        this.snapTo(other.getX(), other.getY(), other.getZ(), this.getYRot(), this.getXRot());
        other.snapTo(x, y, z, other.getYRot(), other.getXRot());
        level.playSound(null, this.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                this.getSoundSource(), 1.0F, 1.5F);
        this.swapCooldown = SWAP_COOLDOWN;
    }

    private void vanish(ServerLevel level) {
        level.sendParticles(DUST, this.getX(), this.getY(0.5D), this.getZ(), 30, 0.4D, 0.4D, 0.4D, 0.05D);
        level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY(0.5D), this.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.02D);
        level.playSound(null, this.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                this.getSoundSource(), 0.8F, 1.2F);
        this.discard();
    }

    private void summonWave(ServerLevel level, LivingEntity target) {
        int existing = this.myIllusions(level).size();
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

    private List<Mirage> myIllusions(ServerLevel level) {
        return level.getEntitiesOfClass(Mirage.class,
                this.getBoundingBox().inflate(64.0D),
                m -> m.isIllusion() && this.getUUID().equals(m.ownerUUID));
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
        if (this.swapCooldown > 0) this.swapCooldown--;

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
            currentTarget.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 80));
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

    private double groundHeight(double x, double z) {
        BlockPos pos = BlockPos.containing(x, 0, z);
        if (!this.level().hasChunkAt(pos)) {
            return this.getY();
        }
        return this.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
    }

    private double clampY(double y) {
        return Mth.clamp(y, this.level().getMinY() + 2, this.level().getMaxY() - 4);
    }

    private double cruiseY(double x, double z) {
        return this.clampY(this.groundHeight(x, z) + CRUISE_ALTITUDE);
    }

    private boolean isSkyBound(LivingEntity e) {
        if (e.isFallFlying()) return true;
        return e.getY() - this.groundHeight(e.getX(), e.getZ()) > SKY_HEIGHT;
    }

    private boolean isValidPrey(LivingEntity e, double rangeMul, boolean checkSight) {
        if (!e.isAlive() || !this.canAttack(e)) return false;
        if (e instanceof Player p && (p.isCreative() || p.isSpectator())) return false;

        double d2 = this.distanceToSqr(e);
        if (this.isSkyBound(e)) {
            double r = SKY_DETECT_RANGE * rangeMul;
            return d2 <= r * r && (!checkSight || this.hasLineOfSight(e));
        }
        double dx = e.getX() - this.getX();
        double dz = e.getZ() - this.getZ();
        double r = GROUND_DETECT_RANGE * rangeMul;
        return dx * dx + dz * dz <= r * r && this.level().canSeeSky(e.blockPosition());
    }

    private static class MirageMoveControl extends MoveControl {
        MirageMoveControl(Mob mob) {
            super(mob);
        }

        @Override
        public void tick() {
            if (this.operation != Operation.MOVE_TO) return;

            Vec3 to = new Vec3(this.wantedX - this.mob.getX(),
                    this.wantedY - this.mob.getY(),
                    this.wantedZ - this.mob.getZ());
            double dist = to.length();
            if (dist < 0.5D) {
                this.operation = Operation.WAIT;
                return;
            }
            Vec3 dir = to.scale(1.0D / dist);

            double maxSpeed = this.mob.getAttributeValue(Attributes.FLYING_SPEED) * this.speedModifier;
            Vec3 desired = dir.scale(Math.min(maxSpeed, Math.max(0.15D, dist * 0.5D)));
            Vec3 v = this.mob.getDeltaMovement();
            this.mob.setDeltaMovement(v.add(desired.subtract(v).scale(0.15D)));

            float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0D / Math.PI)) - 90.0F;
            this.mob.setYRot(Mth.approachDegrees(this.mob.getYRot(), yaw, 10.0F));
            this.mob.yBodyRot = this.mob.getYRot();
            double horizontal = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
            this.mob.setXRot((float) (Mth.atan2(dir.y, horizontal) * (180.0D / Math.PI)));
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MirageAttackGoal());
        this.goalSelector.addGoal(2, new MirageCruiseGoal());
        this.targetSelector.addGoal(1, new MirageSkyTargetGoal());
    }

    private class MirageCruiseGoal extends Goal {
        private Vec3 waypoint;

        MirageCruiseGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return Mirage.this.getTarget() == null;
        }

        @Override
        public boolean canContinueToUse() {
            return Mirage.this.getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.pickWaypoint();
        }

        @Override
        public void tick() {
            if (this.waypoint == null
                    || Mirage.this.distanceToSqr(this.waypoint) < 9.0D
                    || Mirage.this.random.nextInt(200) == 0) {
                this.pickWaypoint();
            }
            Mirage.this.getMoveControl().setWantedPosition(this.waypoint.x, this.waypoint.y, this.waypoint.z, 1.0D);
        }

        private void pickWaypoint() {
            RandomSource r = Mirage.this.random;
            double angle = r.nextDouble() * Math.PI * 2;
            double dist = 24.0D + r.nextDouble() * 24.0D;
            double x = Mirage.this.getX() + Math.cos(angle) * dist;
            double z = Mirage.this.getZ() + Math.sin(angle) * dist;
            double y = Mirage.this.cruiseY(x, z) + r.nextDouble() * 8.0D - 4.0D;
            this.waypoint = new Vec3(x, Mirage.this.clampY(y), z);
        }
    }

    private class MirageSkyTargetGoal extends Goal {
        private LivingEntity candidate;
        private int scanDelay;

        MirageSkyTargetGoal() {
            this.setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (Mirage.this.isIllusion()) return false;
            if (--this.scanDelay > 0) return false;
            this.scanDelay = reducedTickDelay(10);

            if (!(Mirage.this.level() instanceof ServerLevel level)) return false;

            double best = Double.MAX_VALUE;
            this.candidate = null;
            for (ServerPlayer p : level.players()) {
                if (!Mirage.this.isValidPrey(p, 1.0D, true)) continue;
                double score = Mirage.this.distanceToSqr(p) * (Mirage.this.isSkyBound(p) ? 0.25D : 1.0D);
                if (score < best) {
                    best = score;
                    this.candidate = p;
                }
            }
            return this.candidate != null;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity t = Mirage.this.getTarget();
            return t != null && Mirage.this.isValidPrey(t, 1.5D, false);
        }

        @Override
        public void start() {
            Mirage.this.setTarget(this.candidate);
        }

        @Override
        public void stop() {
            Mirage.this.setTarget(null);
            this.candidate = null;
        }
    }

    private enum Phase { STALK, STRIKE, RETREAT }

    private class MirageAttackGoal extends Goal {
        private Phase phase = Phase.STALK;
        private int phaseTicks;
        private int stalkDuration;
        private float angle;
        private Vec3 retreatPoint = Vec3.ZERO;
        private Vec3 lastTargetPos;
        private Vec3 targetVelocity = Vec3.ZERO;

        MirageAttackGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = Mirage.this.getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.angle = Mirage.this.random.nextFloat() * (float) (Math.PI * 2);
            this.lastTargetPos = null;
            this.enter(Phase.STALK);
        }

        private void enter(Phase next) {
            this.phase = next;
            this.phaseTicks = 0;
            LivingEntity target = Mirage.this.getTarget();
            if (target == null) return;
            boolean sky = Mirage.this.isSkyBound(target);

            if (next == Phase.STALK) {
                this.stalkDuration = sky
                        ? 25 + Mirage.this.random.nextInt(30)
                        : 50 + Mirage.this.random.nextInt(50);
            } else if (next == Phase.RETREAT) {
                Vec3 away = Mirage.this.position().subtract(target.position());
                away = new Vec3(away.x, 0.0D, away.z);
                away = away.lengthSqr() < 1.0E-4D
                        ? new Vec3(Math.cos(this.angle), 0.0D, Math.sin(this.angle))
                        : away.normalize();
                double x = Mirage.this.getX() + away.x * 24.0D;
                double z = Mirage.this.getZ() + away.z * 24.0D;
                double y = sky
                        ? target.getY() + 8.0D + Mirage.this.random.nextDouble() * 8.0D
                        : Mirage.this.cruiseY(x, z);
                this.retreatPoint = new Vec3(x, Mirage.this.clampY(y), z);
            }
        }

        @Override
        public void tick() {
            LivingEntity target = Mirage.this.getTarget();
            if (target == null || !(Mirage.this.level() instanceof ServerLevel level)) return;

            this.phaseTicks++;

            Vec3 pos = target.position();
            if (this.lastTargetPos != null) {
                this.targetVelocity = pos.subtract(this.lastTargetPos);
            }
            this.lastTargetPos = pos;

            boolean sky = Mirage.this.isSkyBound(target);
            MoveControl move = Mirage.this.getMoveControl();

            switch (this.phase) {
                case STALK -> {
                    this.angle += 0.04F;
                    double radius = 14.0D;
                    double ty = Mirage.this.clampY(sky ? target.getY() + 4.0D : target.getY() + 28.0D);
                    move.setWantedPosition(
                            target.getX() + Math.cos(this.angle) * radius,
                            ty,
                            target.getZ() + Math.sin(this.angle) * radius,
                            1.2D);

                    boolean atAltitude = Math.abs(Mirage.this.getY() - ty) < 8.0D;
                    if (this.phaseTicks > this.stalkDuration
                            && (atAltitude || this.phaseTicks > this.stalkDuration + 100)) {
                        this.enter(Phase.STRIKE);
                    }
                }
                case STRIKE -> {
                    double dist = Mirage.this.distanceTo(target);
                    double leadTicks = Mth.clamp(dist / 1.2D, 0.0D, 20.0D);
                    Vec3 aim = target.position()
                            .add(0.0D, target.getBbHeight() * 0.5D, 0.0D)
                            .add(this.targetVelocity.scale(leadTicks));
                    move.setWantedPosition(aim.x, Mirage.this.clampY(aim.y), aim.z, 2.2D);

                    if (Mirage.this.getBoundingBox().inflate(0.3D).intersects(target.getBoundingBox())) {
                        if (!Mirage.this.isIllusion()) {
                            Mirage.this.doHurtTarget(level, target);
                            level.playSound(null, Mirage.this.blockPosition(), SoundEvents.PHANTOM_BITE,
                                    Mirage.this.getSoundSource(), 1.0F, 1.0F);
                        }
                        this.enter(Phase.RETREAT);
                    } else if (this.phaseTicks > 50) {
                        this.enter(Phase.RETREAT);
                    }
                }
                case RETREAT -> {
                    move.setWantedPosition(this.retreatPoint.x, this.retreatPoint.y, this.retreatPoint.z, 1.4D);
                    if (this.phaseTicks > 40 || Mirage.this.position().distanceToSqr(this.retreatPoint) < 9.0D) {
                        this.enter(Phase.STALK);
                    }
                }
            }
        }
    }
}