package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.necrocraft.world.entity.minion.AbstractMinion;

import java.util.function.Predicate;

public interface JobStoragePolicy {
    Predicate<ItemStack> depositFilter(ServerLevel level, AbstractMinion minion);

    default void onDeposited(AbstractMinion minion, BlockPos container, ItemStack deposited, long now) {}
}