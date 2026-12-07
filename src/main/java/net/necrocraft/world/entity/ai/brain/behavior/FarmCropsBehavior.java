package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.necrocraft.world.entity.ai.goal.farmer.FarmingUtil;
import net.necrocraft.world.entity.minion.AbstractMinion;

/**
 * Brain port of {@code FarmCropsGoal}: a sedentary minion harvests the nearest
 * fully grown crop, stores the drops and replants a seed if it has one.
 */
public class FarmCropsBehavior extends AbstractWorkBehavior {
    private static final int VERTICAL_RADIUS = 2;

    public FarmCropsBehavior(double speedModifier, int horizontalRadius) {
        super(speedModifier, horizontalRadius, VERTICAL_RADIUS);
    }

    @Override
    protected boolean canWork(AbstractMinion minion) {
        return minion.isSedentary();
    }

    @Override
    protected boolean isValidTarget(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
    }

    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
            return;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        for (ItemStack drop : Block.getDrops(state, level, pos, blockEntity, minion, ItemStack.EMPTY)) {
            ItemStack leftover = minion.storeItemStack(drop);
            if (!leftover.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), leftover);
            }
        }

        level.removeBlock(pos, false);

        Item seed = FarmingUtil.cropToSeedMap().get(crop);
        if (seed != null && minion.consumeItem(seed, 1)) {
            level.setBlockAndUpdate(pos, crop.defaultBlockState());
        }
    }
}