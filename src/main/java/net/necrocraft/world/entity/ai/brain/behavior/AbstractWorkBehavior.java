package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Shared skeleton of the three farmer goals ({@code FarmCropsGoal},
 * {@code PlantSeedsGoal}, {@code TillFarmlandGoal}): rescan every 20 ticks for
 * the nearest valid block, walk to it, do the job once in range.
 * <p>
 * Mutual exclusion: while running, a work behavior holds
 * {@link ModMemoryModules#WORKING}; the other work behaviors (and
 * {@link FollowOwnerBehavior}) refuse to start / continue while it is set.
 * Register work behaviors <b>before</b> follow so that, on the same tick, work wins.
 * <p>
 * Like {@link FollowOwnerBehavior}, it drives the navigation directly and yields
 * to any goal currently holding the MOVE flag (combat, storing...).
 */
public abstract class AbstractWorkBehavior extends Behavior<AbstractMinion> {
    private static final int MAX_RUN_TICKS = 600;
    private static final int RESCAN_INTERVAL_TICKS = 20;
    private static final double INTERACT_RANGE_SQ = 3.0D;

    private final double speedModifier;
    private final int horizontalRadius;
    private final int verticalRadius;

    private @Nullable BlockPos targetPos;
    private int rescanCooldown;

    protected AbstractWorkBehavior(double speedModifier, int horizontalRadius, int verticalRadius) {
        super(Map.of(ModMemoryModules.WORKING.get(), MemoryStatus.VALUE_ABSENT), MAX_RUN_TICKS);
        this.speedModifier = speedModifier;
        this.horizontalRadius = horizontalRadius;
        this.verticalRadius = verticalRadius;
    }

    /** Cheap, per-tick precondition (sedentary, has seed, has hoe...). */
    protected abstract boolean canWork(AbstractMinion minion);

    /**
     * Whether {@code pos} is a block this behavior wants to act on. Override this OR the
     * minion-aware variant below (which is the one actually used by the scan).
     */
    protected boolean isValidTarget(Level level, BlockPos pos) {
        return false;
    }

    /**
     * Minion-aware variant of {@link #isValidTarget(Level, BlockPos)}, used by the scan and by
     * {@link #canStillUse}. Defaults to the position-only check, so existing behaviors are
     * unchanged; override it when validity depends on the minion (inventory, profession...).
     */
    protected boolean isValidTarget(Level level, AbstractMinion minion, BlockPos pos) {
        return isValidTarget(level, pos);
    }

    /**
     * Lower wins. Only called on valid targets; the scan picks the lowest {@code (priority, distance)}.
     * Defaults to 0 for everything, i.e. plain "nearest target".
     */
    protected int priorityOf(Level level, AbstractMinion minion, BlockPos pos) {
        return 0;
    }

    /** Squared distance under which {@link #work} is called. Override for tall/offset blocks. */
    protected double interactRangeSq() {
        return INTERACT_RANGE_SQ;
    }

    /**
     * Per-target variant of {@link #interactRangeSq()}, used when the range depends on what is being
     * worked on (tasks of different blocks). Defaults to the fixed range.
     */
    protected double interactRangeSq(Level level, AbstractMinion minion, BlockPos pos) {
        return interactRangeSq();
    }

    /** Does the job on {@code pos}; called once the minion is within interact range. */
    protected abstract void work(ServerLevel level, AbstractMinion minion, BlockPos pos);

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, AbstractMinion minion) {
        if (!canWork(minion) || minion.isMovementControlledByGoal()) {
            return false;
        }
        if (this.rescanCooldown > 0) {
            this.rescanCooldown--;
            return false;
        }
        this.rescanCooldown = RESCAN_INTERVAL_TICKS;
        this.targetPos = findNearestTarget(level, minion);
        return this.targetPos != null;
    }

    @Override
    protected boolean canStillUse(ServerLevel level, AbstractMinion minion, long gameTime) {
        return this.targetPos != null
                && canWork(minion)
                && !minion.isMovementControlledByGoal()
                && isValidTarget(level, minion, this.targetPos);
    }

    @Override
    protected void start(ServerLevel level, AbstractMinion minion, long gameTime) {
        minion.getBrain().setMemory(ModMemoryModules.WORKING.get(), Unit.INSTANCE);
        moveTowardTarget(minion);
    }

    @Override
    protected void tick(ServerLevel level, AbstractMinion minion, long gameTime) {
        BlockPos pos = this.targetPos;
        if (pos == null) {
            return;
        }

        minion.getLookControl().setLookAt(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);

        if (minion.distanceToSqr(Vec3.atCenterOf(pos)) <= interactRangeSq(level, minion, pos)) {
            minion.getNavigation().stop();
            work(level, minion, pos);
            this.targetPos = null;
        } else if (minion.getNavigation().isDone()) {
            moveTowardTarget(minion);
        }
    }

    @Override
    protected void stop(ServerLevel level, AbstractMinion minion, long gameTime) {
        this.targetPos = null;
        minion.getBrain().eraseMemory(ModMemoryModules.WORKING.get());
        if (!minion.isMovementControlledByGoal()) {
            minion.getNavigation().stop();
        }
    }

    private void moveTowardTarget(AbstractMinion minion) {
        BlockPos pos = this.targetPos;
        if (pos != null) {
            minion.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, this.speedModifier);
        }
    }

    private @Nullable BlockPos findNearestTarget(Level level, AbstractMinion minion) {
        BlockPos origin = minion.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos best = null;
        int bestPriority = Integer.MAX_VALUE;
        double bestDistSq = Double.MAX_VALUE;

        for (int dx = -this.horizontalRadius; dx <= this.horizontalRadius; dx++) {
            for (int dz = -this.horizontalRadius; dz <= this.horizontalRadius; dz++) {
                for (int dy = -this.verticalRadius; dy <= this.verticalRadius; dy++) {
                    cursor.setWithOffset(origin, dx, dy, dz);
                    if (isValidTarget(level, minion, cursor)) {
                        int priority = priorityOf(level, minion, cursor);
                        double distSq = origin.distSqr(cursor);
                        if (priority < bestPriority || (priority == bestPriority && distSq < bestDistSq)) {
                            bestPriority = priority;
                            bestDistSq = distSq;
                            best = cursor.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }
}