package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.necrocraft.world.entity.ai.goal.farmer.FarmingUtil;
import net.necrocraft.world.entity.minion.AbstractMinion;

import java.util.Map;

/**
 * Brain port of {@code PlantSeedsGoal}: a sedentary minion with the auto-plant
 * bonus plants a carried seed on the nearest empty farmland.
 * (The {@code canAutoPlant()} gate used to live in a {@code GatedGoal} wrapper.)
 */
public class PlantSeedsBehavior extends AbstractWorkBehavior {
    private static final int VERTICAL_RADIUS = 2;

    public PlantSeedsBehavior(double speedModifier, int horizontalRadius) {
        super(speedModifier, horizontalRadius, VERTICAL_RADIUS);
    }

    @Override
    protected boolean canWork(AbstractMinion minion) {
        return minion.isSedentary() && minion.canAutoPlant() && hasAnySeed(minion);
    }

    @Override
    protected boolean isValidTarget(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() == Blocks.FARMLAND
                && level.getBlockState(pos.above()).isAir();
    }

    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!isValidTarget(level, pos)) {
            return;
        }
        for (Map.Entry<Block, Item> entry : FarmingUtil.cropToSeedMap().entrySet()) {
            if (minion.consumeItem(entry.getValue(), 1)) {
                level.setBlockAndUpdate(pos.above(), entry.getKey().defaultBlockState());
                return;
            }
        }
    }

    private static boolean hasAnySeed(AbstractMinion minion) {
        for (Item seed : FarmingUtil.cropToSeedMap().values()) {
            if (minion.hasItem(seed)) {
                return true;
            }
        }
        return false;
    }
}