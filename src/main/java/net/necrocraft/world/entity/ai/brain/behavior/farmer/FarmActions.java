package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.necrocraft.util.DropBonus;
import net.necrocraft.util.FarmingUtil;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;

import java.util.ArrayList;
import java.util.List;

/**
 * Every farmer rule ("can I act on this block?") and action ("do it") in one place.
 * {@link FarmTask} only wires them to permissions; nothing here depends on the brain.
 * <p>
 * Permission checks that belong to a <i>side effect</i> of an action (replanting or
 * fertilizing after a harvest) live in {@link #harvest}, so a minion never does with
 * a harvest what it is not allowed to do on its own.
 */
public final class FarmActions {
    private static final int BONE_MEAL_RADIUS_AFTER_HARVEST = 1;

    private FarmActions() {
    }

    public static boolean canTill(Level level, BlockPos pos) {
        if (!FarmingUtil.isTillableSoil(level.getBlockState(pos))) {
            return false;
        }
        BlockPos above = pos.above();
        if (!level.getBlockState(above).isAir()) {
            return false;
        }
        return FarmPlanner.isHydratable(level, pos)
                && FarmPlanner.hasEnoughLight(level, above)
                && touchesFieldOrWater(level, pos)
                && !FarmPlanner.wouldSmotherStem(level, above);
    }

    public static void till(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!canTill(level, pos) || !FarmPlanner.damageHoe(level, minion)) {
            return;
        }
        level.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState());
        level.playSound(null, pos, SoundEvents.HOE_TILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
        FarmPlanner.plantBest(level, minion, pos.above());
    }

    private static boolean touchesFieldOrWater(Level level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos neighbour = pos.offset(dx, 0, dz);
                if (level.getBlockState(neighbour).is(Blocks.FARMLAND) || FarmPlanner.isWater(level, neighbour)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean canPlant(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.FARMLAND)
                && level.getBlockState(pos.above()).isAir()
                && !FarmPlanner.wouldSmotherStem(level, pos.above());
    }

    public static void plant(ServerLevel level, AbstractMinion minion, BlockPos farmlandPos) {
        if (canPlant(level, farmlandPos)) {
            FarmPlanner.plantBest(level, minion, farmlandPos.above());
        }
    }

    public static boolean canHarvest(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        return FarmPlanner.isStemFruit(level, pos);
    }

    public static void harvest(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!canHarvest(level, pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        Block harvested = state.getBlock();
        boolean fruit = FarmPlanner.isStemFruit(level, pos);

        ItemStack tool = FarmPlanner.bestHarvestTool(level, minion);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        List<ItemStack> drops = DropBonus.apply(minion,
                Block.getDrops(state, level, pos, blockEntity, minion, tool));

        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        level.removeBlock(pos, false);

        List<ItemStack> overflow = new ArrayList<>();
        for (ItemStack drop : drops) {
            ItemStack leftover = minion.storeItemStack(drop);
            if (!leftover.isEmpty()) {
                overflow.add(leftover);
            }
        }

        if (!fruit && minion.hasPermission(MinionPermission.AUTO_PLANT)) {
            replant(level, minion, pos, harvested, overflow);
        }

        for (ItemStack stack : overflow) {
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), stack);
            }
        }

        if (!fruit && minion.hasPermission(MinionPermission.AUTO_FERTILIZE)) {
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

    public static boolean hasBoneMeal(AbstractMinion minion) {
        return minion.hasItem(Items.BONE_MEAL);
    }

    public static boolean canFertilize(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (!(block instanceof CropBlock) && !(block instanceof StemBlock)) {
            return false;
        }
        BonemealableBlock growable = (BonemealableBlock) block;
        return growable.isValidBonemealTarget(level, pos, state);
    }

    public static void fertilize(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!canFertilize(level, pos) || !hasBoneMeal(minion)) {
            return;
        }
        if (BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, null)) {
            minion.consumeItem(Items.BONE_MEAL, 1);
            level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
        }
    }

    private static void fertilizeAround(ServerLevel level, AbstractMinion minion, BlockPos center) {
        for (BlockPos cursor : BlockPos.betweenClosed(
                center.offset(-BONE_MEAL_RADIUS_AFTER_HARVEST, 0, -BONE_MEAL_RADIUS_AFTER_HARVEST),
                center.offset(BONE_MEAL_RADIUS_AFTER_HARVEST, 0, BONE_MEAL_RADIUS_AFTER_HARVEST))) {
            if (!hasBoneMeal(minion)) {
                return;
            }
            fertilize(level, minion, cursor.immutable());
        }
    }

    public static boolean hasFertilizableCrop(ServerLevel level, AbstractMinion minion, int horizontalRadius) {
        BlockPos center = minion.blockPosition();
        for (BlockPos cursor : BlockPos.betweenClosed(
                center.offset(-horizontalRadius, -FarmTask.MAX_VERTICAL_RADIUS, -horizontalRadius),
                center.offset(horizontalRadius, FarmTask.MAX_VERTICAL_RADIUS, horizontalRadius))) {
            if (canFertilize(level, cursor)) {
                return true;
            }
        }
        return false;
    }
}