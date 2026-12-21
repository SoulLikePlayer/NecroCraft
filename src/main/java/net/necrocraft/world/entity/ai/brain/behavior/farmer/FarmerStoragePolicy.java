package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.necrocraft.util.FarmingUtil;
import net.necrocraft.world.entity.ai.brain.behavior.FetchFromChestBehavior;
import net.necrocraft.world.entity.ai.brain.behavior.JobStoragePolicy;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;

import java.util.function.Predicate;

/**
 * What the farmer keeps when it empties its inventory into a chest. Each kept item is
 * justified by the permission that uses it, instead of "one missing permission = deposit everything".
 */
public final class FarmerStoragePolicy implements JobStoragePolicy {
    private static final int PLANT_VERTICAL_RADIUS = 2;
    private final int workRadius;

    private static final int KEEP_PLANTABLES_MAX = 512;

    /**
     * @param workRadius horizontal radius in which planting work is looked for
     */
    public FarmerStoragePolicy(int workRadius) {
        this.workRadius = workRadius;
    }

    /**
     * Builds the deposit rule: hoes are always kept, bone meal and plantables only when useful.
     *
     * @param level  the minion's level
     * @param minion the farmer
     * @return a predicate returning {@code true} for stacks to put in the chest
     */
    @Override
    public Predicate<ItemStack> depositFilter(ServerLevel level, AbstractMinion minion) {
        boolean farmland = FarmActions.usesFarmland(minion);
        boolean keepBoneMeal = farmland && minion.hasPermission(MinionPermission.AUTO_FERTILIZE);
        boolean keepPlantables = wantsPlantables(minion)
                && (FarmActions.plantableCount(minion) <= KEEP_PLANTABLES_MAX
                || hasPlantingWork(level, minion, workRadius));

        return stack -> {
            if (FarmingUtil.isHoe(stack)) return false;
            if (keepBoneMeal && stack.is(Items.BONE_MEAL)) return false;
            return !keepPlantables || !FarmActions.isPlantable(minion, stack);
        };
    }

    /**
     * Remembers a chest that received seeds, if the minion has {@code SEED_SCAVENGING}.
     *
     * @param minion    the farmer
     * @param container the chest position
     * @param deposited the stack put in the chest
     * @param now       the current game time
     */
    @Override
    public void onDeposited(AbstractMinion minion, BlockPos container, ItemStack deposited, long now) {
        boolean plantable = FarmActions.isPlantable(minion, deposited);
        if (minion.hasPermission(MinionPermission.SEED_SCAVENGING) && plantable) {
            FarmerFetchSpecs.seedMemory(minion)
                    .markWithSeeds(FetchFromChestBehavior.canonical(minion.level(), container), now);
        }
    }

    /**
     * @param level      the minion's level
     * @param minion     the farmer
     * @param workRadius horizontal search radius
     * @return {@code true} if a nearby block can be planted or tilled with the current permissions
     */
    public static boolean hasPlantingWork(ServerLevel level, AbstractMinion minion, int workRadius) {
        boolean plant = minion.hasPermission(MinionPermission.AUTO_PLANT);
        boolean till = FarmActions.usesFarmland(minion)
                && minion.hasPermission(MinionPermission.AUTO_TILL) && FarmPlanner.hasHoe(minion);

        if (!plant && !till) {
            return false;
        }
        BlockPos center = minion.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-workRadius, -PLANT_VERTICAL_RADIUS, -workRadius),
                center.offset(workRadius, PLANT_VERTICAL_RADIUS, workRadius))) {
            if ((plant && FarmActions.canPlant(level, minion, pos)) || (till && FarmActions.canTill(level, pos))) {
                return true;
            }
        }
        return false;
    }

    public static boolean wantsPlantables(AbstractMinion m) {
        return m.hasPermission(MinionPermission.AUTO_PLANT)
                || (FarmActions.usesFarmland(m) && m.hasPermission(MinionPermission.AUTO_TILL));
    }
}