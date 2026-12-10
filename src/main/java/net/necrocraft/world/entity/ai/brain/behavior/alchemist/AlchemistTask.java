package net.necrocraft.world.entity.ai.brain.behavior.alchemist;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionProfession;
import org.jspecify.annotations.Nullable;

/**
 * One alchemist job = "am I allowed to do it?" + "is this block a target?" + "do it", exactly like
 * {@code FarmTask} for the farmer. {@link AlchemistWorkBehavior} runs them all with one scan.
 * <p>
 * <b>Declaration order is the priority.</b> Today there is a single task; the day the alchemist gets a
 * second station (cauldron, enchanting table, potion delivery chest...) it is one new constant here:
 * no new behavior, no new brain wiring. What happens <i>on</i> a station (several ordered steps) stays
 * inside the task, like {@link BrewStep} does for the brewing stand.
 */
public enum AlchemistTask {
    BREW(2, 6.0D) {
        @Override
        boolean allowed(AbstractMinion m) {
            return m.getProfession() == MinionProfession.ALCHEMIST;
        }

        @Override
        boolean canTarget(Level l, AbstractMinion m, BlockPos p) {
            return l.getBlockState(p).is(Blocks.BREWING_STAND)
                    && l.getBlockEntity(p) instanceof BrewingStandBlockEntity stand
                    && BrewStep.next(l, m, stand) != null;
        }

        @Override
        void run(ServerLevel l, AbstractMinion m, BlockPos p) {
            BrewStep.perform(l, m, p);
        }
    };

    private static final AlchemistTask[] ORDER = values();

    public static final int MAX_VERTICAL_RADIUS = computeMaxVerticalRadius();

    private final int verticalRadius;
    private final double interactRangeSq;

    AlchemistTask(int verticalRadius, double interactRangeSq) {
        this.verticalRadius = verticalRadius;
        this.interactRangeSq = interactRangeSq;
    }

    abstract boolean allowed(AbstractMinion minion);

    abstract boolean canTarget(Level level, AbstractMinion minion, BlockPos pos);

    abstract void run(ServerLevel level, AbstractMinion minion, BlockPos pos);

    public double interactRangeSq() {
        return interactRangeSq;
    }

    private static int computeMaxVerticalRadius() {
        int max = 0;
        for (AlchemistTask task : values()) {
            max = Math.max(max, task.verticalRadius);
        }
        return max;
    }

    public static boolean anyAllowed(AbstractMinion minion) {
        for (AlchemistTask task : ORDER) {
            if (task.allowed(minion)) {
                return true;
            }
        }
        return false;
    }

    public static @Nullable AlchemistTask at(Level level, AbstractMinion minion, BlockPos pos) {
        int dy = Math.abs(pos.getY() - minion.getBlockY());
        for (AlchemistTask task : ORDER) {
            if (dy <= task.verticalRadius && task.allowed(minion) && task.canTarget(level, minion, pos)) {
                return task;
            }
        }
        return null;
    }
}