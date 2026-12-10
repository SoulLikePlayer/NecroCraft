package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;
import org.jspecify.annotations.Nullable;

/**
 * One farmer job = "am I allowed / equipped to do it?" + "is this block a target?" + "do it".
 * <p>
 * <b>Declaration order is the priority</b> (till, then plant, then harvest, then fertilize),
 * exactly the order the four former behaviors were registered in. {@link FarmWorkBehavior}
 * picks the best target by {@code (priority, distance)}.
 * <p>
 * Adding a task (e.g. composting) means adding one constant here: no new behavior, no new brain wiring.
 */
public enum FarmTask {
    TILL(1) {
        @Override
        boolean allowed(AbstractMinion m) {
            return m.hasPermission(MinionPermission.AUTO_TILL) && FarmPlanner.hasHoe(m);
        }

        @Override
        boolean canTarget(Level l, BlockPos p) {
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
            return m.isSedentary() && m.hasPermission(MinionPermission.AUTO_PLANT) && FarmPlanner.hasAnySeed(m);
        }

        @Override
        boolean canTarget(Level l, BlockPos p) {
            return FarmActions.canPlant(l, p);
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
        boolean canTarget(Level l, BlockPos p) {
            return FarmActions.canHarvest(l, p);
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
                    && FarmActions.hasBoneMeal(m);
        }

        @Override
        boolean canTarget(Level l, BlockPos p) {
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

    FarmTask(int verticalRadius) {
        this.verticalRadius = verticalRadius;
    }

    /** Cheap, per-tick check: permission + equipment + state. */
    abstract boolean allowed(AbstractMinion minion);

    /** Is {@code pos} a block this task wants to act on? (position only, no minion) */
    abstract boolean canTarget(Level level, BlockPos pos);

    abstract void run(ServerLevel level, AbstractMinion minion, BlockPos pos);

    private static int computeMaxVerticalRadius() {
        int max = 0;
        for (FarmTask task : values()) {
            max = Math.max(max, task.verticalRadius);
        }
        return max;
    }

    public static boolean anyAllowed(AbstractMinion minion) {
        for (FarmTask task : ORDER) {
            if (task.allowed(minion)) {
                return true;
            }
        }
        return false;
    }

    public static @Nullable FarmTask at(Level level, AbstractMinion minion, BlockPos pos) {
        int dy = Math.abs(pos.getY() - minion.getBlockY());
        for (FarmTask task : ORDER) {
            if (dy <= task.verticalRadius && task.allowed(minion) && task.canTarget(level, pos)) {
                return task;
            }
        }
        return null;
    }
}