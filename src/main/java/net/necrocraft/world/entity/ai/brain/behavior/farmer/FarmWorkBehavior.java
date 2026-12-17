package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractWorkBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/**
 * The whole farmer work loop in one behavior: till, plant, harvest and bone-meal.
 * <p>
 * What the minion may do is decided by {@link FarmTask#allowedTasks}, i.e. by its permissions and
 * equipment: remove {@code AUTO_PLANT} and planting targets simply stop existing for it, with
 * no behavior to unregister. One scan, one {@code WORKING} lock, one navigation.
 */
public class FarmWorkBehavior extends AbstractWorkBehavior {

    private Set<FarmTask> cachedTasks = Set.of();
    private @Nullable AbstractMinion cachedMinion;
    private long cachedTime;

    /**
     * @param speedModifier    walking speed multiplier towards targets
     * @param horizontalRadius horizontal scan radius in blocks
     */
    public FarmWorkBehavior(double speedModifier, int horizontalRadius) {
        super(speedModifier, horizontalRadius, FarmTask.MAX_VERTICAL_RADIUS);
    }

    /**
     * Returns the allowed tasks, computed at most once per tick and minion.
     *
     * @param minion the farmer
     * @return the allowed tasks in priority order
     */
    private Set<FarmTask> tasksOf(AbstractMinion minion) {
        long now = minion.level().getGameTime();
        if (minion != cachedMinion || now != cachedTime) {
            cachedTasks = FarmTask.allowedTasks(minion);
            cachedMinion = minion;
            cachedTime = now;
        }
        return cachedTasks;
    }

    /**
     * @param minion the farmer
     * @return {@code true} if at least one task is allowed
     */
    @Override
    protected boolean canWork(AbstractMinion minion) {
        return !tasksOf(minion).isEmpty();
    }

    /**
     * @param level  the level being scanned
     * @param minion the farmer
     * @param pos    the candidate block
     * @return {@code true} if a task applies to the block
     */
    @Override
    protected boolean isValidTarget(Level level, AbstractMinion minion, BlockPos pos) {
        return FarmTask.at(level, minion, pos, tasksOf(minion)) != null;
    }

    /**
     * @param level  the level being scanned
     * @param minion the farmer
     * @param pos    the candidate block
     * @return the task rank (lower is more urgent), or {@link Integer#MAX_VALUE} if none
     */
    @Override
    protected int priorityOf(Level level, AbstractMinion minion, BlockPos pos) {
        FarmTask task = FarmTask.at(level, minion, pos, tasksOf(minion));
        return task == null ? Integer.MAX_VALUE : task.ordinal();
    }

    /**
     * Runs the task matching the reached block.
     *
     * @param level  the server level
     * @param minion the farmer
     * @param pos    the reached block
     */
    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        FarmTask task = FarmTask.at(level, minion, pos, tasksOf(minion));
        if (task != null) {
            task.run(level, minion, pos);
            cachedMinion = null; // The inventory may have changed.
        }
    }
}