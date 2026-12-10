package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractWorkBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;

/**
 * Brain port of {@code PlantSeedsGoal}: a sedentary minion with the auto-plant
 * bonus plants a carried seed on the nearest empty farmland, choosing the crop
 * that keeps the field in alternating rows (no growth penalty, see
 * {@link FarmPlanner#chooseCrop}) instead of always the same seed.
 */
public class PlantSeedsBehavior extends AbstractWorkBehavior {
    private static final int VERTICAL_RADIUS = 2;

    public PlantSeedsBehavior(double speedModifier, int horizontalRadius) {
        super(speedModifier, horizontalRadius, VERTICAL_RADIUS);
    }

    @Override
    protected boolean canWork(AbstractMinion minion) {
        return minion.isSedentary() && minion.hasPermission(MinionPermission.AUTO_PLANT) && FarmPlanner.hasAnySeed(minion);
    }

    @Override
    protected boolean isValidTarget(Level level, BlockPos pos) {
        return canPlantAt(level, pos);
    }

    public static boolean canPlantAt(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.FARMLAND)
                && level.getBlockState(pos.above()).isAir()
                && !FarmPlanner.wouldSmotherStem(level, pos.above());
    }

    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (isValidTarget(level, pos)) {
            FarmPlanner.plantBest(level, minion, pos.above());
        }
    }
}