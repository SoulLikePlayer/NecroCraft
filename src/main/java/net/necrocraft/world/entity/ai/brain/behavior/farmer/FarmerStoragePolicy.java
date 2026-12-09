package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.necrocraft.util.FarmingUtil;
import net.necrocraft.world.entity.ai.brain.behavior.JobStoragePolicy;
import net.necrocraft.world.entity.minion.AbstractMinion;

import java.util.function.Predicate;

public final class FarmerStoragePolicy implements JobStoragePolicy {
    private static final int PLANT_VERTICAL_RADIUS = 2;
    private final int workRadius;

    public FarmerStoragePolicy(int workRadius) { this.workRadius = workRadius; }

    @Override
    public Predicate<ItemStack> depositFilter(ServerLevel level, AbstractMinion minion) {
        boolean farmer = minion.canAutoPlant() || minion.canAutoTill() || minion.canScavengeSeeds();
        if (!farmer) {
            return stack -> true;               // pas fermier : aucune contrainte
        }
        boolean keepSeeds = hasPlantingWork(level, minion, workRadius);
        return stack -> {
            if (FarmingUtil.isHoe(stack) || stack.is(Items.BONE_MEAL)) return false;
            if (keepSeeds && FarmPlanner.isSeed(stack.getItem())) return false;
            return true;
        };
    }

    @Override
    public void onDeposited(AbstractMinion minion, BlockPos container, ItemStack deposited, long now) {
        if (minion.canScavengeSeeds() && FarmPlanner.isSeed(deposited.getItem())) {
            FetchSeedsFromChestBehavior.memoryOf(minion)
                    .markWithSeeds(FetchSeedsFromChestBehavior.canonical(minion.level(), container), now);
        }
    }

    public static boolean hasPlantingWork(ServerLevel level, AbstractMinion minion, int workRadius) {
        boolean plant = minion.canAutoPlant();
        boolean till = minion.canAutoTill() && FarmPlanner.hasHoe(minion);
        if (!plant && !till) {
            return false;
        }
        BlockPos center = minion.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-workRadius, -PLANT_VERTICAL_RADIUS, -workRadius),
                center.offset(workRadius, PLANT_VERTICAL_RADIUS, workRadius))) {
            if ((plant && PlantSeedsBehavior.canPlantAt(level, pos))
                    || (till && TillFarmlandBehavior.canTillAt(level, pos))) {
                return true;
            }
        }
        return false;
    }
}