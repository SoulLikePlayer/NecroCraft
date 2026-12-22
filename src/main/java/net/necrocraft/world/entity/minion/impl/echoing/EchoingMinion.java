package net.necrocraft.world.entity.minion.impl.echoing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.impl.SkeletonMinion;
import net.necrocraft.world.item.ModItems;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.function.BiConsumer;


public class EchoingMinion extends SkeletonMinion implements VibrationSystem {

    static {
        SYNCED_BONUS.add(ModItems.ECHOING_BONE_BONUS_ITEM);
        SYNCED_BONUS.add(ModItems.SCULKED_RADAR_BONUS_ITEM);
    }

    private static final int TARGET_MEMORY = 100;
    private static final int SEARCH_MEMORY = 300;

    private static final double MAX_DISTANCE_FROM_OWNER_SQR = 24.0D * 24.0D;

    private static final double INVESTIGATE_OWNER_RANGE_SQR = 10.0D * 10.0D;

    private final DynamicGameEventListener<VibrationSystem.@NotNull Listener> dynamicVibrationListener =
            new DynamicGameEventListener<>(new VibrationSystem.Listener(this));
    private final VibrationSystem.Data vibrationData = new VibrationSystem.Data();
    private final VibrationSystem.User vibrationUser = new EchoingMinionVibrationUser();

    private @Nullable BlockPos lastHeardPos;
    private int lastHeardTick;

    private @Nullable LivingEntity heardTarget;
    private int targetHeardTick;

    /**
     * @param type  the entity type this minion is instantiated from
     * @param level the level the minion is created in
     */
    public EchoingMinion(EntityType<? extends @NotNull PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public @Nullable Holder<@NotNull MobEffect> getMinionEffect() {
        return MobEffects.DARKNESS;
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

    /**
     * @return {@code true} if this minion is currently allowed to react to noises:
     * it needs an owner, must not be sedentary and must not be corrupted
     */
    public boolean canListen() {
        return this.getOwner() != null && !this.isSedentary() && !this.getNemesis();
    }

    /**
     * @param entity the candidate culprit of a noise
     * @return {@code true} if {@code entity} is considered an enemy of this minion's owner:
     * a hostile mob, a mob targeting the owner, or the last entity that hurt the owner.
     * The owner, this minion and the owner's other minions are never enemies.
     */
    private boolean isEnemyOfOwner(LivingEntity entity) {
        LivingEntity owner = this.getOwner();
        if (owner == null || entity == owner || entity == this || !entity.isAlive()) {
            return false;
        }
        if (entity instanceof AbstractMinion other && other.isSummonedBy(owner)) {
            return false;
        }
        if (this.isAlliedTo(entity) || !this.canAttack(entity)) {
            return false;
        }
        if (entity.distanceToSqr(owner) > MAX_DISTANCE_FROM_OWNER_SQR) {
            return false;
        }
        return entity instanceof Enemy
                || (entity instanceof Mob mob && mob.getTarget() == owner)
                || owner.getLastHurtByMob() == entity;
    }

    /**
     * Called when a vibration is received (or when this minion is hurt). Does nothing
     * unless the culprit is an enemy of the owner.
     */
    private void hear(ServerLevel level, BlockPos pos, @Nullable Entity source, @Nullable Entity projectileOwner) {
        if (!this.canListen()) {
            return;
        }

        Entity culprit = projectileOwner != null ? projectileOwner : source;
        if (!(culprit instanceof LivingEntity living) || !this.isEnemyOfOwner(living)) {
            return;
        }

        this.lastHeardPos = pos;
        this.lastHeardTick = this.tickCount;

        LivingEntity current = this.getTarget();
        boolean canRetarget = current == null || !current.isAlive() || current == this.heardTarget;
        if (canRetarget) {
            if (current != living) {
                level.playSound(null, this.blockPosition(), SoundEvents.SCULK_CLICKING,
                        this.getSoundSource(), 1.0F, 0.7F);
                this.setTarget(living);
            }
            this.heardTarget = living;
            this.targetHeardTick = this.tickCount;
        }
    }

    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && source.getEntity() instanceof LivingEntity attacker) {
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
        }
    }

    private void tickHearing(ServerLevel level) {
        if (this.heardTarget != null) {
            LivingEntity target = this.getTarget();
            if (target != this.heardTarget || !this.heardTarget.isAlive()) {
                this.heardTarget = null;
            } else if (this.tickCount - this.targetHeardTick > TARGET_MEMORY) {
                this.setTarget(null);
                this.heardTarget = null;
            }
        }

        if (!this.canListen()) {
            this.lastHeardPos = null;
            return;
        }

        LivingEntity owner = this.getOwner();
        if (this.getTarget() == null && this.lastHeardPos != null) {
            if (this.tickCount - this.lastHeardTick > SEARCH_MEMORY) {
                this.lastHeardPos = null;
            } else {
                Vec3 spot = Vec3.atBottomCenterOf(this.lastHeardPos);
                if (this.distanceToSqr(spot) < 4.0D) {
                    this.lastHeardPos = null;
                } else if (owner != null
                        && this.distanceToSqr(owner) < INVESTIGATE_OWNER_RANGE_SQR
                        && (this.getNavigation().isDone() || this.tickCount % 20 == 0)) {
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

    private class EchoingMinionVibrationUser implements VibrationSystem.User {
        private final PositionSource positionSource =
                new EntityPositionSource(EchoingMinion.this, EchoingMinion.this.getEyeHeight());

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
            if (EchoingMinion.this.isNoAi() || EchoingMinion.this.isDeadOrDying() || !EchoingMinion.this.canListen()) {
                return false;
            }
            Entity source = context.sourceEntity();
            if (source == EchoingMinion.this) {
                return false;
            }
            return level.getWorldBorder().isWithinBounds(pos);
        }

        @Override
        public void onReceiveVibration(@NotNull ServerLevel level, @NotNull BlockPos pos,
                                       @NotNull Holder<@NotNull GameEvent> event, @Nullable Entity source,
                                       @Nullable Entity projectileOwner, float receivingDistance) {
            EchoingMinion.this.hear(level, pos, source, projectileOwner);
        }
    }
}