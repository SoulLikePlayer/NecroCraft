package net.necrocraft.world.entity.ai.brain.behavior.alchemist;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.necrocraft.world.entity.minion.AbstractMinion;

/**
 * A read-only snapshot of "minion + brewing stand" for one decision. The stand is the single source
 * of truth (nothing is remembered between two passes); expensive questions are computed lazily, once.
 * <p>
 * Vanilla stand layout: slots 0-2 = bottles, slot 3 = ingredient, slot 4 = blaze powder.
 * The ingredient slot is emptied by vanilla when a brew completes, so
 * "ingredient slot non-empty and compatible" means "brewing in progress".
 */
final class BrewContext {
    static final int BOTTLE_SLOTS = 3;
    static final int INGREDIENT_SLOT = 3;
    static final int FUEL_SLOT = 4;

    private static final int UNSET = -2;

    final Level level;
    final AbstractMinion minion;
    final BrewingStandBlockEntity stand;
    final ItemStack ingredient;
    final ItemStack fuel;
    final ItemStack bottle;
    final boolean hasBlaze;

    private final PotionBrewing recipes;
    private Boolean brewingNow;
    private Boolean canStart;
    private int pickSlot = UNSET;

    /** Reads the stand and the minion's inventory; modifies neither. */
    BrewContext(Level level, AbstractMinion minion, BrewingStandBlockEntity stand) {
        this.level = level;
        this.minion = minion;
        this.stand = stand;
        this.recipes = level.potionBrewing();
        this.ingredient = stand.getItem(INGREDIENT_SLOT);
        this.fuel = stand.getItem(FUEL_SLOT);
        this.bottle = firstBottle(stand);
        this.hasBlaze = minion.hasItem(Items.BLAZE_POWDER);
    }

    boolean ingredientPresent() {
        return !ingredient.isEmpty();
    }

    boolean hasBottle() {
        return !bottle.isEmpty();
    }

    boolean fuelEmpty() {
        return fuel.isEmpty();
    }

    /** The ingredient slot is compatible with at least one bottle: vanilla is brewing. */
    boolean isBrewing() {
        if (brewingNow == null) {
            boolean result = false;
            for (int i = 0; i < BOTTLE_SLOTS && !result; i++) {
                result = recipes.hasMix(stand.getItem(i), ingredient);
            }
            brewingNow = result;
        }
        return brewingNow;
    }

    /** Slot in the minion's inventory of the next ingredient for the stand's bottle, or -1. */
    int pickSlot() {
        if (pickSlot == UNSET) {
            pickSlot = hasBottle() ? BrewRules.pickIngredientSlot(recipes, minion, bottle) : -1;
        }
        return pickSlot;
    }

    /** Cached {@link BrewRules#canStartBatch}. */
    boolean canStartBatch() {
        if (canStart == null) {
            canStart = BrewRules.canStartBatch(level, minion);
        }
        return canStart;
    }

    /** {@code true} if the stand holds no bottle that could still be brewed further. */
    boolean onlyFinishedPotions() {
        for (int i = 0; i < BOTTLE_SLOTS; i++) {
            ItemStack stack = stand.getItem(i);
            if (!stack.isEmpty() && BrewRules.stageOf(stack) != BrewRules.Stage.EFFECT_POTION) {
                return false;
            }
        }
        return true;
    }

    /** Non-mutating "would {@code stack} (at least partly) fit" check. */
    boolean canFit(ItemStack stack) {
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack existing = minion.getItem(slot);
            if (existing.isEmpty()
                    || (ItemStack.isSameItemSameComponents(existing, stack)
                    && existing.getCount() < existing.getMaxStackSize())) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack firstBottle(BrewingStandBlockEntity stand) {
        for (int i = 0; i < BOTTLE_SLOTS; i++) {
            ItemStack stack = stand.getItem(i);
            if (!stack.isEmpty()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}