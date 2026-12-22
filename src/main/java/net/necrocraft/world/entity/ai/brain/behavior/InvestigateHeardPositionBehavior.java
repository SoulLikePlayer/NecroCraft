package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.impl.echoing.EchoingMinion;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Brain port of the "walk to the last heard noise" part of
 * {@link EchoingMinion}: when a vibration published a
 * {@link ModMemoryModules#HEARD_POSITION} and the minion has no target, it
 * walks to that spot, then forgets it once it has arrived.
 * <p>
 * Like {@link FollowOwnerBehavior}, this is a "phase 1" behavior: it drives the
 * navigation directly instead of going through WALK_TARGET. To avoid fighting
 * the other behaviors that also drive the navigation, it
 * <ul>
 *     <li>publishes {@link ModMemoryModules#INVESTIGATING} while it runs, which
 *     makes {@link FollowOwnerBehavior} yield;</li>
 *     <li>yields to goals holding the MOVE flag and to
 *     {@link ModMemoryModules#WORKING};</li>
 *     <li>starts closer to the owner ({@link #START_RANGE_SQR}) than the
 *     distance at which it gives up ({@link #KEEP_RANGE_SQR}), so it never
 *     ping-pongs with the follow behavior (which starts at 10 blocks).</li>
 * </ul>
 * Must be registered first in the IDLE activity, only for {@link EchoingMinion}.
 */
public class InvestigateHeardPositionBehavior extends Behavior<@NotNull AbstractMinion> {
    private static final int MAX_RUN_TICKS = 600;
    private static final int RECALC_INTERVAL = 10;
    private static final double ARRIVED_DISTANCE_SQR = 4.0D;

    private static final double START_RANGE_SQR = 8.0D * 8.0D;
    private static final double KEEP_RANGE_SQR = 10.0D * 10.0D;

    private int timeToRecalcPath;

    public InvestigateHeardPositionBehavior() {
        super(Map.of(
                ModMemoryModules.HEARD_POSITION.get(), MemoryStatus.VALUE_PRESENT,
                ModMemoryModules.INVESTIGATING.get(), MemoryStatus.VALUE_ABSENT), MAX_RUN_TICKS);
    }

    private static boolean mayInvestigate(AbstractMinion minion, double ownerRangeSqr) {
        if (!(minion instanceof EchoingMinion echoing) || !echoing.canListen() || minion.getTarget() != null) {
            return false;
        }
        LivingEntity owner = minion.getOwner();
        return owner != null
                && minion.distanceToSqr(owner) < ownerRangeSqr
                && !minion.isMovementControlledByGoal()
                && !minion.getBrain().hasMemoryValue(ModMemoryModules.WORKING.get());
    }

    private static @Nullable Vec3 heardSpot(AbstractMinion minion) {
        return minion.getBrain()
                .getMemory(ModMemoryModules.HEARD_POSITION.get())
                .map(Vec3::atBottomCenterOf)
                .orElse(null);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, AbstractMinion minion) {
        Vec3 spot = heardSpot(minion);
        return spot != null
                && minion.distanceToSqr(spot) >= ARRIVED_DISTANCE_SQR
                && mayInvestigate(minion, START_RANGE_SQR);
    }

    @Override
    protected boolean canStillUse(ServerLevel level, AbstractMinion minion, long gameTime) {
        Vec3 spot = heardSpot(minion);
        return spot != null
                && minion.distanceToSqr(spot) >= ARRIVED_DISTANCE_SQR
                && mayInvestigate(minion, KEEP_RANGE_SQR);
    }

    @Override
    protected void start(ServerLevel level, AbstractMinion minion, long gameTime) {
        this.timeToRecalcPath = 0;
        minion.getBrain().setMemory(ModMemoryModules.INVESTIGATING.get(), Unit.INSTANCE);
    }

    @Override
    protected void tick(ServerLevel level, AbstractMinion minion, long gameTime) {
        Vec3 spot = heardSpot(minion);
        if (spot != null && --this.timeToRecalcPath <= 0) {
            this.timeToRecalcPath = RECALC_INTERVAL;
            minion.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0D);
        }
    }

    @Override
    protected void stop(ServerLevel level, AbstractMinion minion, long gameTime) {
        Brain<AbstractMinion> brain = minion.getBrain();
        brain.eraseMemory(ModMemoryModules.INVESTIGATING.get());

        Vec3 spot = heardSpot(minion);
        if (spot == null || minion.distanceToSqr(spot) < ARRIVED_DISTANCE_SQR) {
            brain.eraseMemory(ModMemoryModules.HEARD_POSITION.get());
        }

        if (!minion.isMovementControlledByGoal()) {
            minion.getNavigation().stop();
        }
    }
}