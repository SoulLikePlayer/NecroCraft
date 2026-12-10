package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractWorkBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;

/**
 * The whole farmer work loop in one behavior: till, plant, harvest and bone-meal.
 * <p>
 * What the minion may do is decided by {@link FarmTask#allowed}, i.e. by its permissions and
 * equipment: remove {@code AUTO_PLANT} and planting targets simply stop existing for it, with
 * no behavior to unregister. One scan, one {@code WORKING} lock, one navigation.
 */
public class FarmWorkBehavior extends AbstractWorkBehavior {

    public FarmWorkBehavior(double speedModifier, int horizontalRadius) {
        super(speedModifier, horizontalRadius, FarmTask.MAX_VERTICAL_RADIUS);
    }

    @Override
    protected boolean canWork(AbstractMinion minion) {
        return FarmTask.anyAllowed(minion);
    }

    @Override
    protected boolean isValidTarget(Level level, AbstractMinion minion, BlockPos pos) {
        return FarmTask.at(level, minion, pos) != null;
    }

    @Override
    protected int priorityOf(Level level, AbstractMinion minion, BlockPos pos) {
        FarmTask task = FarmTask.at(level, minion, pos);
        return task == null ? Integer.MAX_VALUE : task.ordinal();
    }

    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        FarmTask task = FarmTask.at(level, minion, pos);
        if (task != null) {
            task.run(level, minion, pos);
        }
    }
}