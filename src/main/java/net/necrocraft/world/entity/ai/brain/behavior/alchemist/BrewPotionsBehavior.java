package net.necrocraft.world.entity.ai.brain.behavior.alchemist;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractWorkBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionProfession;

/**
 * Walks to a brewing stand and does <b>one</b> step of the brewing chain per visit
 * (see {@link AlchemistPlanner}): fuel, bottles, next ingredient, collect, or take back a
 * leftover ingredient. Between two steps vanilla brews on its own; the stand is "not
 * actionable" while it brews, so this behavior simply doesn't start until it is done.
 * <p>
 * Everything is re-read from the stand each time, so no state is kept here.
 */
public class BrewPotionsBehavior extends AbstractWorkBehavior {
    private static final int VERTICAL_RADIUS = 2;
    private static final double INTERACT_RANGE_SQ = 6.0D;

    public BrewPotionsBehavior(double speedModifier, int horizontalRadius) {
        super(speedModifier, horizontalRadius, VERTICAL_RADIUS);
    }

    @Override
    protected boolean canWork(AbstractMinion minion) {
        return minion.getProfession() == MinionProfession.ALCHEMIST;
    }

    @Override
    protected boolean isValidTarget(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.BREWING_STAND);
    }

    @Override
    protected boolean isValidTarget(Level level, AbstractMinion minion, BlockPos pos) {
        return isValidTarget(level, pos)
                && level.getBlockEntity(pos) instanceof BrewingStandBlockEntity stand
                && AlchemistPlanner.nextStep(level, minion, stand) != AlchemistPlanner.Step.NONE;
    }

    @Override
    protected double interactRangeSq() {
        return INTERACT_RANGE_SQ;
    }

    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        AlchemistPlanner.performStep(level, minion, pos);
    }
}