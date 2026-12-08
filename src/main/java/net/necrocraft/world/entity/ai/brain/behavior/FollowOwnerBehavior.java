package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.level.pathfinder.PathType;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Brain port of {@code FollowSummonerGoal}: path to the owner once further than
 * {@code startDistance}, stop once within {@code stopDistance}, teleport when
 * the owner is too far (see {@link AbstractMinion#shouldTryTeleportToOwner()}).
 * <p>
 * Phase 1: drives the navigation directly (like the goal did) instead of going
 * through WALK_TARGET/MoveToTargetSink, so it can coexist with the remaining goals.
 * <p>
 * Yields while a goal holding the MOVE flag is running, which preserves the old
 * priority-7 semantics (farming, storing, melee/bow/spear all pre-empted following).
 * <p>
 * Also yields while {@link ModMemoryModules#INVESTIGATING} is set (the Echoing minion walking
 * to a heard noise, see {@link InvestigateHeardPositionBehavior}), and does not cancel the
 * navigation when it stops in that case.
 */
public class FollowOwnerBehavior extends Behavior<@NotNull AbstractMinion> {
    private static final int MAX_RUN_TICKS = 1200;
    private static final int RECALC_INTERVAL = 10;

    private final float speedModifier;
    private final double startDistanceSqr;
    private final double stopDistanceSqr;

    private int timeToRecalcPath;
    private float oldWaterCost;

    public FollowOwnerBehavior(float speedModifier, float startDistance, float stopDistance) {
        super(Map.of(), MAX_RUN_TICKS);
        this.speedModifier = speedModifier;
        this.startDistanceSqr = startDistance * startDistance;
        this.stopDistanceSqr = stopDistance * stopDistance;
    }

    private static boolean mayFollow(AbstractMinion minion, LivingEntity owner) {
        return owner != null
                && !minion.isSedentary()
                && !minion.getNemesis()
                && !minion.getWandering()
                && !minion.unableToMoveToOwner()
                && !minion.isMovementControlledByGoal()
                && !minion.getBrain().hasMemoryValue(ModMemoryModules.WORKING.get())
                && !minion.getBrain().hasMemoryValue(ModMemoryModules.INVESTIGATING.get());
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, AbstractMinion minion) {
        LivingEntity owner = minion.getOwner();
        return mayFollow(minion, owner) && minion.distanceToSqr(owner) >= this.startDistanceSqr;
    }

    @Override
    protected boolean canStillUse(ServerLevel level, AbstractMinion minion, long gameTime) {
        LivingEntity owner = minion.getOwner();
        return mayFollow(minion, owner) && minion.distanceToSqr(owner) > this.stopDistanceSqr;
    }

    @Override
    protected void start(ServerLevel level, AbstractMinion minion, long gameTime) {
        this.timeToRecalcPath = 0;
        this.oldWaterCost = minion.getPathfindingMalus(PathType.WATER);
        minion.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    @Override
    protected void tick(ServerLevel level, AbstractMinion minion, long gameTime) {
        LivingEntity owner = minion.getOwner();
        if (owner == null) {
            return;
        }

        boolean ownerFarAway = minion.shouldTryTeleportToOwner();
        if (!ownerFarAway) {
            minion.getLookControl().setLookAt(owner, 10.0F, (float) minion.getMaxHeadXRot());
        }

        if (--this.timeToRecalcPath <= 0) {
            this.timeToRecalcPath = RECALC_INTERVAL;
            if (ownerFarAway) {
                minion.tryToTeleportToOwner();
            } else {
                minion.getNavigation().moveTo(owner, this.speedModifier);
            }
        }
    }

    @Override
    protected void stop(ServerLevel level, AbstractMinion minion, long gameTime) {
        minion.setPathfindingMalus(PathType.WATER, this.oldWaterCost);
        if (!minion.isMovementControlledByGoal()
                && !minion.getBrain().hasMemoryValue(ModMemoryModules.INVESTIGATING.get())) {
            minion.getNavigation().stop();
        }
    }
}