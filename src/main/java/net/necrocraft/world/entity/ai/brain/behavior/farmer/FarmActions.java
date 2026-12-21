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

import javax.annotation.Nullable;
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
    private static final int ADVANCED_HARVEST_RADIUS = 1;

    /**
     * Utility class, never instantiated.
     */
    private FarmActions() {
    }

    /**
     * Checks whether a block is worth turning into farmland: tillable, free above, lit,
     * hydrated, next to the field or water, and not blocking a stem.
     *
     * @param level  the level containing the block
     * @param pos    the soil block
     * @return {@code true} if the block should be tilled
     */
    public static boolean canTill(Level level, BlockPos pos) {
        if (!FarmingUtil.isTillableSoil(level.getBlockState(pos))) {
            return false;
        }
        BlockPos above = pos.above();
        if (!level.getBlockState(above).isAir()) {
            return false;
        }
        // Cheapest checks first: the hydration scan reads up to 162 blocks.
        return touchesFieldOrWater(level, pos)
                && FarmPlanner.hasEnoughLight(level, above)
                && !FarmPlanner.wouldSmotherStem(level, above)
                && FarmPlanner.isHydratable(level, pos);
    }

    /**
     * Tills the soil with the hoe, then plants it if the minion has {@code AUTO_PLANT}.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the soil block
     */
    public static void till(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!canTill(level, pos) || !FarmPlanner.damageHoe(level, minion)) {
            return;
        }
        level.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState());
        level.playSound(null, pos, SoundEvents.HOE_TILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
        if (minion.hasPermission(MinionPermission.AUTO_PLANT)) {
            FarmPlanner.plantBest(level, minion, pos.above());
        }
    }

    /**
     * Looks at the 8 horizontal neighbours.
     *
     * @param level  the level containing the block
     * @param pos    the soil block
     * @return {@code true} if one neighbour is farmland or water
     */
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

    /**
     * Checks whether the ground can receive the plant of the minion's specialty.
     * The inventory is not checked, see {@link #canPlantNow}.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the soil block
     * @return {@code true} if the spot is free and suitable
     */
    public static boolean canPlant(Level level, AbstractMinion minion, BlockPos pos) {
        return switch (FarmSpecialty.of(minion)) {
            case NETHER_WART -> level.getBlockState(pos).is(Blocks.SOUL_SAND)
                    && level.getBlockState(pos.above()).isAir();
            case KELP -> canPlantKelp(level, pos);
            case FIELD -> level.getBlockState(pos).is(Blocks.FARMLAND)
                    && level.getBlockState(pos.above()).isAir()
                    && !FarmPlanner.wouldSmotherStem(level, pos.above());
        };
    }

    /**
     * Kelp needs two water blocks, the lower one being a source, and no kelp underneath.
     *
     * @param level  the level containing the block
     * @param soilPos the block under the future kelp
     * @return {@code true} if kelp can be planted
     */
    private static boolean canPlantKelp(Level level, BlockPos soilPos) {
        BlockState soil = level.getBlockState(soilPos);
        if (soil.is(Blocks.KELP) || soil.is(Blocks.KELP_PLANT)) {
            return false;
        }
        BlockPos above = soilPos.above();
        return level.getBlockState(above).is(Blocks.WATER)
                && level.getFluidState(above).isSource()
                && FarmPlanner.isWater(level, above.above())
                && Blocks.KELP.defaultBlockState().canSurvive(level, above);
    }

    /**
     * Like {@link #canPlant}, but also requires a carried seed usable at this exact spot,
     * so the minion never walks to a place where it would plant nothing.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the soil block
     * @return {@code true} if planting would succeed
     */
    public static boolean canPlantNow(Level level, AbstractMinion minion, BlockPos pos) {
        return canPlant(level, minion, pos)
                && (!usesFarmland(minion) || FarmPlanner.hasSeedFor(level, minion, pos.above()));
    }

    /**
     * Plants on top of a soil block and consumes one item.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the soil block
     */
    public static void plant(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!canPlant(level, minion, pos)) {
            return;
        }
        switch (FarmSpecialty.of(minion)) {
            case NETHER_WART -> {
                if (minion.consumeItem(Items.NETHER_WART, 1)) {
                    level.setBlockAndUpdate(pos.above(), Blocks.NETHER_WART.defaultBlockState());
                }
            }
            case KELP -> {
                if (minion.consumeItem(Items.KELP, 1)) {
                    level.setBlockAndUpdate(pos.above(), Blocks.KELP.defaultBlockState());
                    level.playSound(null, pos.above(), SoundEvents.WET_GRASS_PLACE, SoundSource.NEUTRAL, 1.0F, 1.0F);
                }
            }
            case FIELD -> FarmPlanner.plantBest(level, minion, pos.above());
        }
    }

    /**
     * Checks whether a block is ripe for the minion's specialty.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the plant or fruit block
     * @return {@code true} if it can be harvested
     */
    public static boolean canHarvest(Level level, AbstractMinion minion, BlockPos pos) {
        BlockState state = level.getBlockState(pos);

        return switch (FarmSpecialty.of(minion)) {
            case NETHER_WART -> FarmingUtil.isMatureNetherWart(state);
            case KELP -> state.is(Blocks.KELP) && level.getBlockState(pos.below()).is(Blocks.KELP_PLANT);
            case FIELD -> state.getBlock() instanceof CropBlock crop
                    ? crop.isMaxAge(state)
                    : FarmPlanner.isStemFruit(level, pos);
        };
    }

    /**
     * What a single harvest removed: nothing, a stem fruit or a crop.
     */
    private enum HarvestResult { NONE, FRUIT, CROP }

    /**
     * Harvests a block, or a 3x3 area for an advanced farmer with {@code CAN_HARVEST_IN_THE_AREA}.
     * With {@code AUTO_FERTILIZE}, bone meal is then applied around harvested field crops.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the targeted block
     */
    public static void harvest(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!canHarvest(level, minion, pos)) {
            return;
        }

        boolean advanced = minion.hasAdvancedJob() && minion.hasPermission(MinionPermission.CAN_HARVEST_IN_THE_AREA);
        boolean harvestedCrop = false;

        if (advanced) {
            for (BlockPos cursor : BlockPos.betweenClosed(
                    pos.offset(-ADVANCED_HARVEST_RADIUS, 0, -ADVANCED_HARVEST_RADIUS),
                    pos.offset(ADVANCED_HARVEST_RADIUS, 0, ADVANCED_HARVEST_RADIUS))) {
                if (harvestOne(level, minion, cursor.immutable()) == HarvestResult.CROP) {
                    harvestedCrop = true;
                }
            }
        } else {
            harvestedCrop = harvestOne(level, minion, pos) == HarvestResult.CROP;
        }

        if (harvestedCrop && usesFarmland(minion) && minion.hasPermission(MinionPermission.AUTO_FERTILIZE)) {
            fertilizeAround(level, minion, pos);
        }
    }

    /**
     * Harvests one block, replants it when allowed and stores the drops.
     * Drops that do not fit in the inventory are dropped in the world.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the block to harvest
     * @return the kind of block removed
     */
    private static HarvestResult harvestOne(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!canHarvest(level, minion, pos)) {
            return HarvestResult.NONE;
        }
        BlockState state = level.getBlockState(pos);
        boolean fruit = FarmPlanner.isStemFruit(level, pos);

        ItemStack tool = FarmPlanner.bestHarvestTool(level, minion);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        List<ItemStack> drops = DropBonus.apply(minion,
                Block.getDrops(state, level, pos, blockEntity, minion, tool));

        // Own copy: replanting takes its seed out of these stacks.
        drops = new ArrayList<>(drops);
        Item only = FarmSpecialty.of(minion).item();
        if (only != null) {
            drops.removeIf(d -> !d.is(only));
        }

        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        level.removeBlock(pos, false);

        if (!fruit && minion.hasPermission(MinionPermission.AUTO_PLANT)) {
            replant(level, minion, pos, state.getBlock(), drops);
        }

        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            ItemStack leftover = minion.storeItemStack(drop);
            if (!leftover.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), leftover);
            }
        }
        return fruit ? HarvestResult.FRUIT : HarvestResult.CROP;
    }

    /**
     * Immediately replants a harvested spot, taking the seed from the drops first.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the now empty crop position
     * @param harvested the block that was removed, preferred for the new crop
     * @param overflow  the harvest drops; one seed may be removed from them
     */
    private static void replant(ServerLevel level, AbstractMinion minion, BlockPos pos,
                                Block harvested, List<ItemStack> overflow) {

        FarmSpecialty specialty = FarmSpecialty.of(minion);
        if (specialty == FarmSpecialty.KELP) {
            return; // The stalk stays in place and grows back.
        }
        if (specialty == FarmSpecialty.NETHER_WART) {
            BlockState wart = Blocks.NETHER_WART.defaultBlockState();
            if (wart.canSurvive(level, pos)
                    && (takeOne(overflow, Items.NETHER_WART) || minion.consumeItem(Items.NETHER_WART, 1))) {
                level.setBlockAndUpdate(pos, wart);
            }
            return;
        }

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

    /**
     * @param stacks the stacks to search
     * @param item   the item to count
     * @return the total amount of the item
     */
    private static int countIn(List<ItemStack> stacks, Item item) {
        int count = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /**
     * Removes one item from the first matching stack.
     *
     * @param stacks the stacks to search
     * @param item   the item to take
     * @return {@code true} if one item was removed
     */
    private static boolean takeOne(List<ItemStack> stacks, Item item) {
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty() && stack.is(item)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    /**
     * @param minion the farmer
     * @return {@code true} if it carries bone meal
     */
    public static boolean hasBoneMeal(AbstractMinion minion) {
        return minion.hasItem(Items.BONE_MEAL);
    }

    /**
     * @param level the level containing the block
     * @param pos   the plant
     * @return {@code true} if it is a crop or stem that bone meal can still grow
     */
    public static boolean canFertilize(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (!(block instanceof CropBlock) && !(block instanceof StemBlock)) {
            return false;
        }
        BonemealableBlock growable = (BonemealableBlock) block;
        return growable.isValidBonemealTarget(level, pos, state);
    }

    /**
     * Applies one bone meal from the inventory.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param pos    the plant
     */
    public static void fertilize(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!canFertilize(level, pos) || !hasBoneMeal(minion)) {
            return;
        }
        if (BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, null)) {
            minion.consumeItem(Items.BONE_MEAL, 1);
            level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
        }
    }

    /**
     * Fertilizes the 3x3 area around a harvest while bone meal remains.
     *
     * @param level  the level containing the block
     * @param minion the farmer
     * @param center the harvested position
     */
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

    /**
     * @param level            the minion's level
     * @param minion           the farmer
     * @param horizontalRadius the search radius around the minion
     * @return {@code true} if at least one crop or stem can be bone-mealed
     */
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

    /**
     * @param minion the farmer
     * @return {@code true} if it carries something its specialty can plant
     */
    public static boolean hasPlantable(AbstractMinion minion) {
        Item only = FarmSpecialty.of(minion).item();
        return only != null ? minion.hasItem(only) : FarmPlanner.hasAnySeed(minion);
    }

    /**
     * @param minion the farmer
     * @param stack  the stack to test
     * @return {@code true} if the minion's specialty plants this item
     */
    public static boolean isPlantable(AbstractMinion minion, ItemStack stack) {
        Item only = FarmSpecialty.of(minion).item();
        return only != null ? stack.is(only) : FarmPlanner.isSeed(stack.getItem());
    }

    /**
     * @param minion the farmer
     * @return {@code true} if its specialty works on farmland
     */
    public static boolean usesFarmland(AbstractMinion minion) {
        return FarmSpecialty.of(minion).usesFarmland();
    }

    public static int plantableCount(AbstractMinion minion) {
        Item only = FarmSpecialty.of(minion).item();
        return only != null ? FarmPlanner.countItem(minion, only) : FarmPlanner.countSeeds(minion);
    }
}