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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * Shared "farm brain" used by {@link TillFarmlandBehavior}, {@link PlantSeedsBehavior}
 * and {@link FarmCropsBehavior} so the three behaviors build and keep the same field.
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

    private record StemType(Block stem, Block attached, Block fruit, Item seed) { }

    private static final int MIN_FRUIT_SLOTS = 2;

    private static final List<StemType> STEMS = List.of(
            new StemType(Blocks.MELON_STEM, Blocks.ATTACHED_MELON_STEM, Blocks.MELON, Items.MELON_SEEDS),
            new StemType(Blocks.PUMPKIN_STEM, Blocks.ATTACHED_PUMPKIN_STEM, Blocks.PUMPKIN, Items.PUMPKIN_SEEDS));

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

        if (!plant.canSurvive(level, cropPos) || !minion.consumeItem(seed, 1)) {
            return false;
        }
        level.setBlockAndUpdate(cropPos, plant);
        return true;
    }

    /** Number of new growth penalties caused by placing {@code crop} at {@code pos}. */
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
     * ({@code overridePos}) treated as holding {@code overrideBlock}.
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

    private static Block blockAt(BlockGetter level, BlockPos pos, BlockPos overridePos, Block overrideBlock) {
        return pos.equals(overridePos) ? overrideBlock : level.getBlockState(pos).getBlock();
    }

    private static boolean matchesOrthogonalNeighbour(BlockGetter level, BlockPos pos, Block crop) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(dir)).is(crop)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isCrop(Block block, Map<Block, Item> seeds) {
        return block instanceof CropBlock || seeds.containsKey(block);
    }

    /** Stable order (registry id) so the column pattern survives restarts, unlike HashMap order. */
    private static List<Block> sortedCrops(Map<Block, Item> seeds) {
        List<Block> crops = new ArrayList<>(seeds.keySet());
        crops.sort(Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString()));
        return crops;
    }

    /**
     * @return {@code true} if farmland at {@code soilPos} would be hydrated. Uses NeoForge's
     * {@code canBeHydrated} (handles modded fluids) and water tickets, like {@code FarmBlock}.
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

    public static boolean hasEnoughLight(Level level, BlockPos cropPos) {
        return level.getRawBrightness(cropPos, 0) >= MIN_GROWTH_LIGHT;
    }

    public static boolean isWater(BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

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

    /** @return {@code true} if {@code item} plants a crop or a melon/pumpkin stem. */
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

    public static boolean hasHoe(AbstractMinion minion) {
        return findHoeHandSlot(minion) != null || findHoeInventorySlot(minion) >= 0;
    }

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

    private static @Nullable EquipmentSlot findHoeHandSlot(AbstractMinion minion) {
        for (EquipmentSlot slot : HAND_SLOTS) {
            if (FarmingUtil.isHoe(minion.getItemBySlot(slot))) {
                return slot;
            }
        }
        return null;
    }

    private static int findHoeInventorySlot(AbstractMinion minion) {
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (!stack.isEmpty() && FarmingUtil.isHoe(stack)) {
                return slot;
            }
        }
        return -1;
    }

    public static @Nullable Item seedFor(Block crop) {
        for (StemType type : STEMS) {
            if (type.stem() == crop) {
                return type.seed();
            }
        }
        return FarmingUtil.cropToSeedMap().get(crop);
    }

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

    private static boolean hasFruitRoom(BlockGetter level, BlockPos stemPos, @Nullable BlockPos ignored,
                                        boolean countFruit) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos slot = stemPos.relative(dir);
            if (slot.equals(ignored)) {
                continue;
            }
            BlockState state = level.getBlockState(slot);
            if (countFruit && isFruit(state.getBlock())) {
                return true;
            }

            if (state.isAir()) {
                BlockState ground = level.getBlockState(slot.below());
                if (ground.is(Blocks.FARMLAND) || ground.is(BlockTags.DIRT)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isStemLike(Block block) {
        for (StemType type : STEMS) {
            if (block == type.stem() || block == type.attached()) {
                return true;
            }
        }
        return false;
    }

    private static boolean isFruit(Block block) {
        for (StemType type : STEMS) {
            if (block == type.fruit()) {
                return true;
            }
        }
        return false;
    }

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
}