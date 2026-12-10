package net.necrocraft.world.entity.ai.brain.behavior.alchemist;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractWorkBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;

/**
 * The whole alchemist work loop in one behavior (replaces {@code BrewPotionsBehavior}): walk to the
 * best station and do <b>one</b> step per visit. Between two steps vanilla brews on its own; a stand
 * that is brewing has no applicable {@link BrewStep}, so it is simply not a target until it is done.
 * <p>
 * What the minion may do is decided by {@link AlchemistTask#allowed}; nothing is kept here.
 */
public class AlchemistWorkBehavior extends AbstractWorkBehavior {

    public AlchemistWorkBehavior(double speedModifier, int horizontalRadius) {
        super(speedModifier, horizontalRadius, AlchemistTask.MAX_VERTICAL_RADIUS);
    }

    @Override
    protected boolean canWork(AbstractMinion minion) {
        return AlchemistTask.anyAllowed(minion);
    }

    @Override
    protected boolean isValidTarget(Level level, AbstractMinion minion, BlockPos pos) {
        return AlchemistTask.at(level, minion, pos) != null;
    }

    @Override
    protected int priorityOf(Level level, AbstractMinion minion, BlockPos pos) {
        AlchemistTask task = AlchemistTask.at(level, minion, pos);
        return task == null ? Integer.MAX_VALUE : task.ordinal();
    }

    @Override
    protected double interactRangeSq(Level level, AbstractMinion minion, BlockPos pos) {
        AlchemistTask task = AlchemistTask.at(level, minion, pos);
        return task == null ? super.interactRangeSq() : task.interactRangeSq();
    }

    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        AlchemistTask task = AlchemistTask.at(level, minion, pos);
        if (task != null) {
            task.run(level, minion, pos);
        }
    }
}