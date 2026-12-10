package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.necrocraft.util.FarmingUtil;
import net.necrocraft.world.entity.ai.brain.MinionAi;
import net.necrocraft.world.entity.ai.brain.behavior.JobStoragePolicy;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class FarmerStoragePolicy implements JobStoragePolicy {
    private static final int PLANT_VERTICAL_RADIUS = 2;
    private final int workRadius;

    public FarmerStoragePolicy(int workRadius) { this.workRadius = workRadius; }

    @Override
    public Predicate<ItemStack> depositFilter(ServerLevel level, AbstractMinion minion) {
        List<MinionPermission> farmerPermission = List.of(MinionPermission.AUTO_TILL, MinionPermission.AUTO_PLANT, MinionPermission.AUTO_FERTILIZE, MinionPermission.SEED_SCAVENGING);

        for(MinionPermission permission : farmerPermission){
            if(!minion.hasPermission(permission)) return stack -> true;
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
        if (minion.hasPermission(MinionPermission.SEED_SCAVENGING) && FarmPlanner.isSeed(deposited.getItem())) {
            FetchSeedsFromChestBehavior.memoryOf(minion)
                    .markWithSeeds(FetchSeedsFromChestBehavior.canonical(minion.level(), container), now);
        }
    }

    public static boolean hasPlantingWork(ServerLevel level, AbstractMinion minion, int workRadius) {
        boolean plant = minion.hasPermission(MinionPermission.AUTO_PLANT);
        boolean till = minion.hasPermission(MinionPermission.AUTO_TILL)
                && FarmPlanner.hasHoe(minion);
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