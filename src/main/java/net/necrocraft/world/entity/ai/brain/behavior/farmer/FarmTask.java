package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

/**
 * One farmer job = "am I allowed / equipped to do it?" + "is this block a target?" + "do it".
 * <p>
 * <b>Declaration order is the priority</b> (till, then plant, then harvest, then fertilize),
 * exactly the order the four former behaviors were registered in. {@link FarmWorkBehavior}
 * picks the best target by {@code (priority, distance)}.
 * <p>
 * The minion's {@link FarmSpecialty} (nether wart, kelp or regular field) restricts what
 * {@link FarmActions} plants and harvests; only the field specialty tills and uses bone meal.
 * <p>
 * Adding a task (e.g. composting) means adding one constant here: no new behavior, no new brain wiring.
 */
public enum FarmTask {
    TILL(1) {
        @Override
        boolean allowed(AbstractMinion m) {
            return m.isSedentary()
                    && m.hasPermission(MinionPermission.AUTO_TILL)
                    && FarmActions.usesFarmland(m)
                    && FarmPlanner.hasHoe(m);
        }

        @Override
        boolean canTarget(Level l, AbstractMinion m, BlockPos p) {
            return FarmActions.canTill(l, p);
        }

        @Override
        void run(ServerLevel l, AbstractMinion m, BlockPos p) {
            FarmActions.till(l, m, p);
        }
    },

    PLANT(2) {
        @Override
        boolean allowed(AbstractMinion m) {
            return m.isSedentary()
                    && m.hasPermission(MinionPermission.AUTO_PLANT)
                    && FarmActions.hasPlantable(m);
        }

        @Override
        boolean canTarget(Level l, AbstractMinion m, BlockPos p) {
            return FarmActions.canPlantNow(l, m, p);
        }

        @Override
        void run(ServerLevel l, AbstractMinion m, BlockPos p) {
            FarmActions.plant(l, m, p);
        }
    },

    HARVEST(2) {
        @Override
        boolean allowed(AbstractMinion m) {
            return m.isSedentary();
        }

        @Override
        boolean canTarget(Level l, AbstractMinion m, BlockPos p) {
            return FarmActions.canHarvest(l, m, p);
        }

        @Override
        void run(ServerLevel l, AbstractMinion m, BlockPos p) {
            FarmActions.harvest(l, m, p);
        }
    },

    FERTILIZE(2) {
        @Override
        boolean allowed(AbstractMinion m) {
            return m.isSedentary()
                    && m.hasPermission(MinionPermission.AUTO_FERTILIZE)
                    && FarmActions.usesFarmland(m)
                    && FarmActions.hasBoneMeal(m);
        }

        @Override
        boolean canTarget(Level l, AbstractMinion m, BlockPos p) {
            return FarmActions.canFertilize(l, p);
        }

        @Override
        void run(ServerLevel l, AbstractMinion m, BlockPos p) {
            FarmActions.fertilize(l, m, p);
        }
    };

    private static final FarmTask[] ORDER = values();

    /** Largest vertical scan radius of any task: the scan radius of {@link FarmWorkBehavior}. */
    public static final int MAX_VERTICAL_RADIUS = computeMaxVerticalRadius();

    private final int verticalRadius;

    /**
     * @param verticalRadius how far above or below the minion this task looks for targets
     */
    FarmTask(int verticalRadius) {
        this.verticalRadius = verticalRadius;
    }

    /**
     * Checks permissions and equipment, independently of any block.
     *
     * @param minion the farmer
     * @return {@code true} if the minion may currently do this task
     */
    abstract boolean allowed(AbstractMinion minion);

    /**
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the candidate block
     * @return {@code true} if this task wants to act on the block
     */
    abstract boolean canTarget(Level level, AbstractMinion minion, BlockPos pos);

    /**
     * Performs the task.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the target block
     */
    abstract void run(ServerLevel level, AbstractMinion minion, BlockPos pos);

    /**
     * @return the largest vertical radius among all tasks
     */
    private static int computeMaxVerticalRadius() {
        int max = 0;
        for (FarmTask task : values()) {
            max = Math.max(max, task.verticalRadius);
        }
        return max;
    }

    /**
     * Evaluates every task once, so a block scan does not re-read the inventory per block.
     *
     * @param minion the farmer
     * @return the allowed tasks, iterated in priority order
     */
    public static Set<FarmTask> allowedTasks(AbstractMinion minion) {
        Set<FarmTask> allowed = EnumSet.noneOf(FarmTask.class);
        for (FarmTask task : ORDER) {
            if (task.allowed(minion)) {
                allowed.add(task);
            }
        }
        return allowed;
    }

    /**
     * Finds the highest-priority task for a block.
     *
     * @param level   the level containing the block
     * @param minion  the farmer
     * @param pos     the candidate block
     * @param allowed the tasks from {@link #allowedTasks}
     * @return the task to run, or {@code null} if the block is not a target
     */
    public static @Nullable FarmTask at(Level level, AbstractMinion minion, BlockPos pos, Set<FarmTask> allowed) {
        int dy = Math.abs(pos.getY() - minion.getBlockY());
        for (FarmTask task : allowed) {
            if (dy <= task.verticalRadius && task.canTarget(level, minion, pos)) {
                return task;
            }
        }
        return null;
    }
}