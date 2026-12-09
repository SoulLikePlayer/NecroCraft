package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.necrocraft.world.entity.minion.AbstractMinion;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class CompositeStoragePolicy implements JobStoragePolicy {
    private final List<JobStoragePolicy> policies;

    public CompositeStoragePolicy(List<JobStoragePolicy> policies) {
        this.policies = List.copyOf(policies);
    }

    @Override
    public Predicate<ItemStack> depositFilter(ServerLevel level, AbstractMinion minion) {
        List<Predicate<ItemStack>> filters = new ArrayList<>(policies.size());
        for (JobStoragePolicy p : policies) {
            filters.add(p.depositFilter(level, minion));
        }
        return stack -> {
            for (Predicate<ItemStack> f : filters) {
                if (!f.test(stack)) return false;
            }
            return true;
        };
    }

    @Override
    public void onDeposited(AbstractMinion minion, BlockPos container, ItemStack deposited, long now) {
        for (JobStoragePolicy p : policies) {
            p.onDeposited(minion, container, deposited, now);
        }
    }
}