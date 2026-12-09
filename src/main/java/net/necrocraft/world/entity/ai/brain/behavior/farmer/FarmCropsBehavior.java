package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractWorkBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;

import java.util.ArrayList;
import java.util.List;

/**
 * Brain port of {@code FarmCropsGoal}: a sedentary minion harvests the nearest
 * fully grown crop (or melon/pumpkin grown by one of its stems) and replants crops on the spot.
 * <ul>
 *     <li>Harvests with its best Fortune hoe if it carries one.</li>
 *     <li>Replants from the harvest itself before anything is dropped.</li>
 *     <li>Melons/pumpkins: only those attached to a stem are harvested; the stem stays
 *     and produces again.</li>
 *     <li>Spends bone meal on young crops and stems around the tile it just worked.</li>
 * </ul>
 */
public class FarmCropsBehavior extends AbstractWorkBehavior {
    private static final int VERTICAL_RADIUS = 2;
    private static final boolean USE_BONE_MEAL = true;
    private static final int BONE_MEAL_RADIUS = 1;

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
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        return FarmPlanner.isStemFruit(level, pos);
    }

    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block harvested = state.getBlock();
        boolean fruit = FarmPlanner.isStemFruit(level, pos);
        if (!fruit && !(harvested instanceof CropBlock crop && crop.isMaxAge(state))) {
            return;
        }

        ItemStack tool = FarmPlanner.bestHarvestTool(level, minion);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        List<ItemStack> drops = Block.getDrops(state, level, pos, blockEntity, minion, tool);

        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        level.removeBlock(pos, false);

        List<ItemStack> overflow = new ArrayList<>();
        for (ItemStack drop : drops) {
            ItemStack leftover = minion.storeItemStack(drop);
            if (!leftover.isEmpty()) {
                overflow.add(leftover);
            }
        }

        if (!fruit) {
            replant(level, minion, pos, harvested, overflow);
        }

        for (ItemStack stack : overflow) {
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), stack);
            }
        }

        if (USE_BONE_MEAL && !fruit) {
            fertilizeAround(level, minion, pos);
        }
    }

    private static void replant(ServerLevel level, AbstractMinion minion, BlockPos pos,
                                Block harvested, List<ItemStack> overflow) {
        Block next = FarmPlanner.chooseCrop(level, pos,
                item -> FarmPlanner.countItem(minion, item) + countIn(overflow, item), harvested);
        if (next == null) {
            return;
        }
        BlockState plant = next.defaultBlockState();
        Item seed = FarmPlanner.seedFor(next);
        if (seed == null || !plant.canSurvive(level, pos)) {
            return;
        }
        if (takeOne(overflow, seed) || minion.consumeItem(seed, 1)) {
            level.setBlockAndUpdate(pos, plant);
        }
    }

    private static void fertilizeAround(ServerLevel level, AbstractMinion minion, BlockPos center) {
        for (BlockPos cursor : BlockPos.betweenClosed(
                center.offset(-BONE_MEAL_RADIUS, 0, -BONE_MEAL_RADIUS),
                center.offset(BONE_MEAL_RADIUS, 0, BONE_MEAL_RADIUS))) {
            if (!minion.hasItem(Items.BONE_MEAL)) {
                return;
            }
            BlockPos pos = cursor.immutable();
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();
            if ((block instanceof CropBlock || block instanceof StemBlock)
                    && block instanceof BonemealableBlock growable
                    && growable.isValidBonemealTarget(level, pos, state)
                    && minion.consumeItem(Items.BONE_MEAL, 1)) {
                growable.performBonemeal(level, level.getRandom(), pos, state);
                level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
            }
        }
    }

    private static int countIn(List<ItemStack> stacks, Item item) {
        int count = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static boolean takeOne(List<ItemStack> stacks, Item item) {
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty() && stack.is(item)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }
}