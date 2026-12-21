package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.world.item.Items;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.ai.brain.SeedChestMemory;
import net.necrocraft.world.entity.ai.brain.behavior.FetchFromChestBehavior;
import net.necrocraft.world.entity.ai.brain.behavior.FetchSpec;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;

import java.util.List;

/**
 * Declares what a farmer fetches from chests: plantables and bone meal.
 */
public final class FarmerFetchSpecs {
    private static final int MAX_PER_SEED_TYPE = 16;
    private static final int MAX_BONE_MEAL = 64;
    private static final int REFILL_BELOW_BONE_MEAL = 32;

    /**
     * Utility class, never instantiated.
     */
    private FarmerFetchSpecs() {
    }

    /**
     * @return the seed fetching rule followed by the bone meal fetching rule
     */
    public static List<FetchSpec> create() {
        return List.of(
                new FetchSpec(
                        ModMemoryModules.SEED_CHESTS.get(),
                        MAX_PER_SEED_TYPE,
                        m -> m.isSedentary()
                                && m.hasPermission(MinionPermission.SEED_SCAVENGING),
                        FarmActions::hasPlantable,
                        FarmActions::isPlantable,
                        (level, m, radius)-> FarmerStoragePolicy.wantsPlantables(m)),
                new FetchSpec(
                        ModMemoryModules.BONE_MEAL_CHESTS.get(),
                        MAX_BONE_MEAL,
                        m -> m.isSedentary()
                                && m.hasPermission(MinionPermission.AUTO_FERTILIZE)
                                && FarmActions.usesFarmland(m),
                        m -> FarmPlanner.countItem(m, Items.BONE_MEAL) >= REFILL_BELOW_BONE_MEAL,
                        (m, stack) -> stack.is(Items.BONE_MEAL),
                        (level, m, radius) -> true));
    }

    /**
     * @param minion the farmer
     * @return the minion's memory of chests containing seeds
     */
    public static SeedChestMemory seedMemory(AbstractMinion minion) {
        return FetchFromChestBehavior.memoryOf(minion, ModMemoryModules.SEED_CHESTS.get());
    }
}