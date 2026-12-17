package net.necrocraft.world.entity.ai.brain.behavior.alchemist;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractWorkBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;

/**
 * The whole alchemist work loop in one behavior: walk to the best target and do <b>one</b> action per
 * visit. Between two visits vanilla brews on its own; a brewing stand has no applicable step
 * (apart from refueling), so it is not a target.
 * <p>
 * Rights are decided by the permissions of {@link AlchemistTask}; nothing is kept here.
 */
public class AlchemistWorkBehavior extends AbstractWorkBehavior {

    /**
     * @param speedModifier    speed multiplier while walking to the target
     * @param horizontalRadius target search radius, in blocks
     */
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