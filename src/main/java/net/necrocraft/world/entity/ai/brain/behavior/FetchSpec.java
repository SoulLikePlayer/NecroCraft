package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.necrocraft.world.entity.ai.brain.SeedChestMemory;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jetbrains.annotations.NotNull;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Describes one kind of item a minion can fetch from chests. Replaces the 5 abstract
 * methods + constructor argument of the former per-item subclasses.
 *
 * @param memory     chest knowledge for this item (one memory per item kind: a chest empty of seeds is not empty of bone meal)
 * @param maxPerType max number of each wanted item type taken per visit
 * @param allowed    permission / state check (cheap, evaluated often)
 * @param alreadyHas the minion already carries what it would come for: it does not go
 * @param wanted     is this stack something this minion should take from the chest? (depends on the minion, e.g. nether wart only)
 * @param hasWork    is there anything around to use the item on? Avoids useless trips
 */
public record FetchSpec(
        MemoryModuleType<@NotNull SeedChestMemory> memory,
        int maxPerType,
        Predicate<AbstractMinion> allowed,
        Predicate<AbstractMinion> alreadyHas,
        BiPredicate<AbstractMinion, ItemStack> wanted,
        WorkCheck hasWork) {

    @FunctionalInterface
    public interface WorkCheck {
        boolean test(ServerLevel level, AbstractMinion minion, int workRadius);
    }
}