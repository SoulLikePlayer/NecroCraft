package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.necrocraft.util.FarmingUtil;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.neoforged.neoforge.common.FarmlandWaterManager;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.function.ToIntFunction;

/**
 * Field planning helpers: crop choice, hydration, light, stems, seeds and hoes.
 * <p>
 * Everything here mirrors vanilla rules:
 * <ul>
 *     <li><b>Growth speed</b> ({@code CropBlock#getGrowthSpeed}): a crop grows at half speed
 *     if the same crop is on both axes (E/W <i>and</i> N/S) or on any diagonal. Rows of one crop
 *     alternating with rows of another (wheat | carrot | wheat...) never trigger it, a
 *     checkerboard always does (diagonals). Moist farmland under the crop and its 8 neighbours
 *     adds speed too, so a contiguous, fully hydrated field is the fastest one.</li>
 *     <li><b>Hydration</b> ({@code FarmBlock#isNearWater}): water within 4 blocks horizontally,
 *     on the same level or one above (never below).</li>
 *     <li><b>Light</b> ({@code CropBlock#randomTick}): raw light &gt;= 9 at the crop, time of day
 *     does not matter.</li>
 * </ul>
 */
public final class FarmPlanner {
    public static final int HYDRATION_RADIUS = 4;
    public static final int MIN_GROWTH_LIGHT = 9;

    private static final int[][] DIAGONALS = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
    private static final EquipmentSlot[] HAND_SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    public static final boolean PLANT_STEMS = true;
    private static final int STEM_CLEARANCE = 2;
    private static final int STEM_BALANCE_RADIUS = 6;

    /**
     * A stem crop and everything related to it.
     *
     * @param stem     the growing stem block
     * @param attached the stem block once a fruit is attached
     * @param fruit    the produced block
     * @param seed     the seed that plants the stem
     */
    private record StemType(Block stem, Block attached, Block fruit, Item seed) { }

    private static final int MIN_FRUIT_SLOTS = 2;

    private static final List<StemType> STEMS = List.of(
            new StemType(Blocks.MELON_STEM, Blocks.ATTACHED_MELON_STEM, Blocks.MELON, Items.MELON_SEEDS),
            new StemType(Blocks.PUMPKIN_STEM, Blocks.ATTACHED_PUMPKIN_STEM, Blocks.PUMPKIN, Items.PUMPKIN_SEEDS));

    /**
     * Utility class, never instantiated.
     */
    private FarmPlanner() {
    }

    /**
     * Picks which crop to plant at {@code cropPos}, by order of importance:
     * <ol>
     *     <li>fewest growth penalties created (for this crop and its 8 neighbours),</li>
     *     <li>{@code preferred} (e.g. the crop just harvested, to keep the field stable),</li>
     *     <li>continues a row (same crop as an orthogonal neighbour),</li>
     *     <li>follows the default pattern: one crop type per X column, cycling through all
     *     known crops, so adjacent columns always differ,</li>
     *     <li>the seed the minion has the most of.</li>
     * </ol>
     *
     * @param stock how many seeds of a given item are available
     * @return the crop block to place, or {@code null} if no seed is available
     */
    public static @Nullable Block chooseCrop(BlockGetter level, BlockPos cropPos,
                                             ToIntFunction<Item> stock, @Nullable Block preferred) {

        if (PLANT_STEMS) {
            Block stem = chooseStem(level, cropPos, stock);
            if (stem != null) {
                return stem;
            }
            if (wouldSmotherStem(level, cropPos)) {
                return null;
            }
        }
        Map<Block, Item> seeds = FarmingUtil.cropToSeedMap();
        List<Block> crops = sortedCrops(seeds);
        if (crops.isEmpty()) {
            return null;
        }
        Block patternCrop = crops.get(Math.floorMod(cropPos.getX(), crops.size()));

        Block best = null;
        int bestScore = Integer.MAX_VALUE;
        int bestStock = 0;
        for (Block crop : crops) {
            int available = stock.applyAsInt(seeds.get(crop));
            if (available <= 0) {
                continue;
            }
            int score = placementCost(level, cropPos, crop, seeds) * 1000;
            if (crop != preferred) {
                score += 100;
            }
            if (!matchesOrthogonalNeighbour(level, cropPos, crop)) {
                score += 10;
            }
            if (crop != patternCrop) {
                score += 1;
            }
            if (score < bestScore || (score == bestScore && available > bestStock)) {
                best = crop;
                bestScore = score;
                bestStock = available;
            }
        }
        return best;
    }

    /**
     * Plants the best crop (see {@link #chooseCrop}) from the minion's inventory.
     *
     * @return {@code true} if something was planted
     */
    public static boolean plantBest(ServerLevel level, AbstractMinion minion, BlockPos cropPos) {
        Block crop = chooseCrop(level, cropPos, item -> countItem(minion, item), null);
        if (crop == null) {
            return false;
        }
        BlockState plant = crop.defaultBlockState();

        Item seed = seedFor(crop);
        if (seed == null || !plant.canSurvive(level, cropPos) || !minion.consumeItem(seed, 1)) {
            return false;
        }

        level.setBlockAndUpdate(cropPos, plant);
        return true;
    }

    /**
     * Number of new growth penalties caused by placing a crop.
     *
     * @param level the level to read
     * @param pos   where the crop would go
     * @param crop  the crop to place
     * @param seeds the crop to seed map
     * @return the number of plants newly penalized
     */
    private static int placementCost(BlockGetter level, BlockPos pos, Block crop, Map<Block, Item> seeds) {
        int cost = isPenalized(level, pos, crop, pos, crop) ? 1 : 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos neighbour = pos.offset(dx, 0, dz);
                Block neighbourCrop = level.getBlockState(neighbour).getBlock();
                if (!isCrop(neighbourCrop, seeds)) {
                    continue;
                }
                boolean after = isPenalized(level, neighbour, neighbourCrop, pos, crop);
                boolean before = isPenalized(level, neighbour, neighbourCrop, pos, Blocks.AIR);
                if (after && !before) {
                    cost++;
                }
            }
        }
        return cost;
    }

    /**
     * Same test as the end of {@code CropBlock#getGrowthSpeed}, with one position
     * treated as holding another block.
     *
     * @param level the level to read
     * @param at            position of the evaluated crop
     * @param crop          the evaluated crop
     * @param overridePos   position to simulate
     * @param overrideBlock block simulated there
     * @return {@code true} if the crop grows at half speed
     */
    private static boolean isPenalized(BlockGetter level, BlockPos at, Block crop,
                                       BlockPos overridePos, Block overrideBlock) {
        boolean eastWest = blockAt(level, at.west(), overridePos, overrideBlock) == crop
                || blockAt(level, at.east(), overridePos, overrideBlock) == crop;
        boolean northSouth = blockAt(level, at.north(), overridePos, overrideBlock) == crop
                || blockAt(level, at.south(), overridePos, overrideBlock) == crop;
        if (eastWest && northSouth) {
            return true;
        }
        for (int[] d : DIAGONALS) {
            if (blockAt(level, at.offset(d[0], 0, d[1]), overridePos, overrideBlock) == crop) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param level the level to read
     * @param pos           the position to read
     * @param overridePos   position to simulate
     * @param overrideBlock block simulated there
     * @return the real or simulated block
     */
    private static Block blockAt(BlockGetter level, BlockPos pos, BlockPos overridePos, Block overrideBlock) {
        return pos.equals(overridePos) ? overrideBlock : level.getBlockState(pos).getBlock();
    }

    /**
     * @param level the level to read
     * @param pos   the center position
     * @param crop  the crop to match
     * @return {@code true} if a horizontal neighbour is the same crop
     */
    private static boolean matchesOrthogonalNeighbour(BlockGetter level, BlockPos pos, Block crop) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(dir)).is(crop)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param block the block to test
     * @param seeds the crop to seed map
     * @return {@code true} if the block is a crop
     */
    private static boolean isCrop(Block block, Map<Block, Item> seeds) {
        return block instanceof CropBlock || seeds.containsKey(block);
    }

    /**
     * Stable order (registry id) so the column pattern survives restarts.
     *
     * @param seeds the crop to seed map
     * @return the crops sorted by registry id
     */
    private static List<Block> sortedCrops(Map<Block, Item> seeds) {
        List<Block> crops = new ArrayList<>(seeds.keySet());
        crops.sort(Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString()));
        return crops;
    }

    /**
     * Mirrors {@code FarmBlock}: NeoForge {@code canBeHydrated} (modded fluids) and water tickets.
     *
     * @param level the level to read
     * @param soilPos the soil block
     * @return {@code true} if farmland there would be hydrated
     */
    public static boolean isHydratable(LevelReader level, BlockPos soilPos) {
        BlockState farmland = Blocks.FARMLAND.defaultBlockState();
        for (BlockPos waterPos : BlockPos.betweenClosed(
                soilPos.offset(-HYDRATION_RADIUS, 0, -HYDRATION_RADIUS),
                soilPos.offset(HYDRATION_RADIUS, 1, HYDRATION_RADIUS))) {
            if (farmland.canBeHydrated(level, soilPos, level.getFluidState(waterPos), waterPos)) {
                return true;
            }
        }
        return FarmlandWaterManager.hasBlockWaterTicket(level, soilPos);
    }

    /**
     * @param level the level to read
     * @param cropPos the crop position
     * @return {@code true} if the raw light allows growth
     */
    public static boolean hasEnoughLight(Level level, BlockPos cropPos) {
        return level.getRawBrightness(cropPos, 0) >= MIN_GROWTH_LIGHT;
    }

    /**
     * @param level the level to read
     * @param pos   the position
     * @return {@code true} if it holds water
     */
    public static boolean isWater(BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    /**
     * @param minion the farmer
     * @param item   the item to count
     * @return the amount carried in the inventory
     */
    public static int countItem(AbstractMinion minion, Item item) {
        int count = 0;
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (!stack.isEmpty() && stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /**
     * @param minion the farmer
     * @return {@code true} if it carries any crop or stem seed
     */
    public static boolean hasAnySeed(AbstractMinion minion) {
        for (Item seed : FarmingUtil.cropToSeedMap().values()) {
            if (minion.hasItem(seed)) {
                return true;
            }
        }

        for (StemType type : STEMS) {
            if (minion.hasItem(type.seed())) {
                return true;
            }
        }

        return false;
    }

    /**
     * Checks that a carried seed can be planted at a given position.
     *
     * @param level the level to read
     * @param minion  the farmer
     * @param cropPos where the plant would go
     * @return {@code true} if a crop or stem can be planted there
     */
    public static boolean hasSeedFor(BlockGetter level, AbstractMinion minion, BlockPos cropPos) {
        if (level instanceof LevelReader reader) {
            for (Map.Entry<Block, Item> entry : FarmingUtil.cropToSeedMap().entrySet()) {
                if (minion.hasItem(entry.getValue())
                        && entry.getKey().defaultBlockState().canSurvive(reader, cropPos)) {
                    return true;
                }
            }
        }
        return PLANT_STEMS && chooseStem(level, cropPos, item -> countItem(minion, item)) != null;
    }

    /**
     * @param item the item to test
     * @return {@code true} if it plants a crop or a melon/pumpkin stem
     */
    public static boolean isSeed(Item item) {
        if (FarmingUtil.cropToSeedMap().containsValue(item)) {
            return true;
        }
        for (StemType type : STEMS) {
            if (type.seed() == item) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param minion the farmer
     * @return {@code true} if it has a hoe in hand or inventory
     */
    public static boolean hasHoe(AbstractMinion minion) {
        return findHoeHandSlot(minion) != null || findHoeInventorySlot(minion) >= 0;
    }

    /**
     * Uses one durability point of a carried hoe, hands first.
     *
     * @param level  the server level
     * @param minion the farmer
     * @return {@code true} if a hoe was found and used
     */
    public static boolean damageHoe(ServerLevel level, AbstractMinion minion) {
        EquipmentSlot handSlot = findHoeHandSlot(minion);
        if (handSlot != null) {
            ItemStack hoeStack = minion.getItemBySlot(handSlot);
            hoeStack.hurtAndBreak(1, level, minion, item -> {});
            minion.setItemSlot(handSlot, hoeStack.isEmpty() ? ItemStack.EMPTY : hoeStack);
            return true;
        }
        int invSlot = findHoeInventorySlot(minion);
        if (invSlot >= 0) {
            ItemStack hoeStack = minion.getItem(invSlot);
            hoeStack.hurtAndBreak(1, level, minion, item -> {});
            minion.setItem(invSlot, hoeStack.isEmpty() ? ItemStack.EMPTY : hoeStack);
            return true;
        }
        return false;
    }

    /**
     * @return the hoe with the highest Fortune level the minion carries (hands or inventory),
     * or {@link ItemStack#EMPTY}. Harvesting crops with it multiplies wheat seeds, carrots,
     * potatoes and beetroot seeds, and costs no durability (crops break instantly).
     */
    public static ItemStack bestHarvestTool(ServerLevel level, AbstractMinion minion) {
        Holder<Enchantment> fortune = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.FORTUNE);
        ItemStack best = ItemStack.EMPTY;
        int bestLevel = -1;
        for (EquipmentSlot slot : HAND_SLOTS) {
            ItemStack stack = minion.getItemBySlot(slot);
            if (FarmingUtil.isHoe(stack)) {
                int lvl = EnchantmentHelper.getItemEnchantmentLevel(fortune, stack);
                if (lvl > bestLevel) {
                    best = stack;
                    bestLevel = lvl;
                }
            }
        }
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (!stack.isEmpty() && FarmingUtil.isHoe(stack)) {
                int lvl = EnchantmentHelper.getItemEnchantmentLevel(fortune, stack);
                if (lvl > bestLevel) {
                    best = stack;
                    bestLevel = lvl;
                }
            }
        }
        return best;
    }

    /**
     * @param minion the farmer
     * @return the hand slot holding a hoe, or {@code null}
     */
    private static @Nullable EquipmentSlot findHoeHandSlot(AbstractMinion minion) {
        for (EquipmentSlot slot : HAND_SLOTS) {
            if (FarmingUtil.isHoe(minion.getItemBySlot(slot))) {
                return slot;
            }
        }
        return null;
    }

    /**
     * @param minion the farmer
     * @return the inventory slot holding a hoe, or -1
     */
    private static int findHoeInventorySlot(AbstractMinion minion) {
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (!stack.isEmpty() && FarmingUtil.isHoe(stack)) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * @param crop a crop or stem block
     * @return the seed that plants it, or {@code null} if unknown
     */
    public static @Nullable Item seedFor(Block crop) {
        for (StemType type : STEMS) {
            if (type.stem() == crop) {
                return type.seed();
            }
        }
        return FarmingUtil.cropToSeedMap().get(crop);
    }

    /**
     * Picks a stem when the spot is far enough from other stems, favouring the rarest type nearby.
     *
     * @param level the level to read
     * @param pos   where the stem would go
     * @param stock how many seeds of an item are available
     * @return the stem block, or {@code null}
     */
    private static @Nullable Block chooseStem(BlockGetter level, BlockPos pos, ToIntFunction<Item> stock) {
        if (hasStemWithin(level, pos, STEM_CLEARANCE) || fruitSlots(level, pos, null, false) < 1) {
            return null;
        }
        StemType best = null;
        int bestNearby = Integer.MAX_VALUE;
        int bestStock = 0;
        for (StemType type : STEMS) {
            int available = stock.applyAsInt(type.seed());
            if (available <= 0) {
                continue;
            }
            int nearby = countStemsNear(level, pos, STEM_BALANCE_RADIUS, type);
            if (best == null || nearby < bestNearby || (nearby == bestNearby && available > bestStock)) {
                best = type;
                bestNearby = nearby;
                bestStock = available;
            }
        }
        return best == null ? null : best.stem();
    }

    /**
     * @param level the level to read
     * @param pos   where a plant would go
     * @return {@code true} if planting there leaves a neighbouring stem too little room
     */
    public static boolean wouldSmotherStem(BlockGetter level, BlockPos pos) {
        if (!PLANT_STEMS) {
            return false;
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos stemPos = pos.relative(dir);
            if (!isStemLike(level.getBlockState(stemPos).getBlock())) {
                continue;
            }
            int before = fruitSlots(level, stemPos, null, true);
            int after = fruitSlots(level, stemPos, pos, true);
            if (after < Math.min(MIN_FRUIT_SLOTS, before)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Counts the places around a stem that can hold a fruit.
     *
     * @param level the level to read
     * @param stemPos    the stem position
     * @param ignored    a position to treat as occupied, or {@code null}
     * @param countFruit whether an existing fruit counts as a slot
     * @return the number of slots, 0 to 4
     */
    private static int fruitSlots(BlockGetter level, BlockPos stemPos, @Nullable BlockPos ignored,
                                  boolean countFruit) {
        int slots = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos slot = stemPos.relative(dir);
            if (slot.equals(ignored)) {
                continue;
            }
            BlockState state = level.getBlockState(slot);
            if (countFruit && isFruit(state.getBlock())) {
                slots++;
            } else if (state.isAir()) {
                BlockState ground = level.getBlockState(slot.below());
                if (ground.is(Blocks.FARMLAND) || ground.is(BlockTags.DIRT)) {
                    slots++;
                }
            }
        }
        return slots;
    }

    /**
     * @param level the level to read
     * @param pos   the block
     * @return {@code true} if it is a fruit still attached to its stem
     */
    public static boolean isStemFruit(BlockGetter level, BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        for (StemType type : STEMS) {
            if (block != type.fruit()) {
                continue;
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(pos.relative(dir)).is(type.attached())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * @param block the block to test
     * @return {@code true} if it is a stem or attached stem
     */
    private static boolean isStemLike(Block block) {
        for (StemType type : STEMS) {
            if (block == type.stem() || block == type.attached()) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param block the block to test
     * @return {@code true} if it is a melon or pumpkin
     */
    private static boolean isFruit(Block block) {
        for (StemType type : STEMS) {
            if (block == type.fruit()) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param level the level to read
     * @param pos    the center
     * @param radius horizontal radius
     * @return {@code true} if a stem is within the radius, center excluded
     */
    private static boolean hasStemWithin(BlockGetter level, BlockPos pos, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if ((dx != 0 || dz != 0)
                        && isStemLike(level.getBlockState(pos.offset(dx, 0, dz)).getBlock())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * @param level the level to read
     * @param pos    the center
     * @param radius horizontal radius
     * @param type   the stem type
     * @return how many stems of that type are nearby
     */
    private static int countStemsNear(BlockGetter level, BlockPos pos, int radius, StemType type) {
        int count = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                Block block = level.getBlockState(pos.offset(dx, 0, dz)).getBlock();
                if (block == type.stem() || block == type.attached()) {
                    count++;
                }
            }
        }
        return count;
    }

    /** @return total amount of crop and stem seeds carried */
    public static int countSeeds(AbstractMinion minion) {
        Set<Item> seeds = new HashSet<>(FarmingUtil.cropToSeedMap().values());
        for (StemType type : STEMS) {
            seeds.add(type.seed());
        }
        int total = 0;
        for (Item seed : seeds) {
            total += countItem(minion, seed);
        }
        return total;
    }
}