package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.ai.brain.SeedChestMemory;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractFetchFromChestBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;

/**
 * Seed Scavenger: a sedentary minion carrying the seed-scavenger bonus that has
 * NO seed in its inventory walks to a nearby chest/barrel and takes seeds
 * (see {@link AbstractFetchFromChestBehavior} for the walking / memory logic).
 * <p>
 * It takes at most {@link #MAX_PER_SEED_TYPE} of each seed type per visit so several crops
 * can be alternated by {@link FarmPlanner#chooseCrop}, and leaves the rest for later.
 */
public class FetchSeedsFromChestBehavior extends AbstractFetchFromChestBehavior {
    private static final int MAX_PER_SEED_TYPE = 16;

    public FetchSeedsFromChestBehavior(double speedModifier, int horizontalRadius, int workRadius) {
        super(speedModifier, horizontalRadius, workRadius, ModMemoryModules.SEED_CHESTS.get());
    }

    @Override
    protected boolean canFetch(AbstractMinion minion) {
        return minion.hasPermission(MinionPermission.SEED_SCAVENGING) && minion.isSedentary();
    }

    @Override
    protected boolean alreadyHasItem(AbstractMinion minion) {
        return FarmPlanner.hasAnySeed(minion);
    }

    @Override
    protected boolean isWanted(ItemStack stack) {
        return FarmPlanner.isSeed(stack.getItem());
    }

    @Override
    protected boolean hasWork(ServerLevel level, AbstractMinion minion, int workRadius) {
        return FarmerStoragePolicy.hasPlantingWork(level, minion, workRadius);
    }

    @Override
    protected int maxPerItemType() {
        return MAX_PER_SEED_TYPE;
    }

    static SeedChestMemory memoryOf(AbstractMinion minion) {
        return memoryOf(minion, ModMemoryModules.SEED_CHESTS.get());
    }
}