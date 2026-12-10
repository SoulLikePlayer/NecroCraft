package net.necrocraft.world.entity.ai.brain.behavior.alchemist;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The single action the minion does on a brewing stand per visit. <b>Stateless</b>: the stand is
 * re-read every time ({@link BrewContext}), so the player touching the stand, a destroyed stand or a
 * reloaded world never leave the minion in an inconsistent state.
 * <p>
 * <b>Declaration order is the priority</b>: the first step whose {@link #applies} is true wins. This is
 * the former {@code AlchemistPlanner#nextStep} decision tree flattened into ordered conditions, so adding
 * a step (e.g. a different fuel, a quality-check) is one constant, not another branch in a tree.
 * <p>
 * A step never "partially" applies: its {@link #run} is only called when {@link #applies} is true on
 * the very same context.
 */
public enum BrewStep {
    /** Blaze powder is needed (brewing in progress, or about to add bottles / an ingredient). */
    ADD_FUEL {
        @Override
        boolean applies(BrewContext c) {
            if (!c.fuelEmpty() || !c.hasBlaze) {
                return false;
            }
            if (c.ingredientPresent()) {
                return c.isBrewing();
            }
            return c.hasBottle() ? c.pickSlot() >= 0 : c.canStartBatch();
        }

        @Override
        boolean run(BrewContext c) {
            if (!c.minion.consumeItem(Items.BLAZE_POWDER, 1)) {
                return false;
            }
            c.stand.setItem(BrewContext.FUEL_SLOT, new ItemStack(Items.BLAZE_POWDER));
            return true;
        }
    },

    /** A leftover ingredient that no bottle can use: take it back. */
    RETRIEVE_INGREDIENT {
        @Override
        boolean applies(BrewContext c) {
            return c.ingredientPresent() && !c.isBrewing() && c.onlyFinishedPotions() && c.canFit(c.ingredient);
        }

        @Override
        boolean run(BrewContext c) {
            ItemStack remainder = c.minion.storeItemStack(c.ingredient.copy());
            c.stand.setItem(BrewContext.INGREDIENT_SLOT, remainder);
            return remainder.getCount() != c.ingredient.getCount();
        }
    },

    /** Empty stand and a whole useful chain is possible: put the water bottles in. */
    ADD_BOTTLES {
        @Override
        boolean applies(BrewContext c) {
            return !c.ingredientPresent() && !c.hasBottle() && !c.fuelEmpty() && c.canStartBatch();
        }

        @Override
        boolean run(BrewContext c) {
            boolean any = false;
            for (int i = 0; i < BrewContext.BOTTLE_SLOTS; i++) {
                ItemStack water = takeWaterBottle(c.minion);
                if (water.isEmpty()) {
                    break;
                }
                c.stand.setItem(i, water);
                any = true;
            }
            return any;
        }
    },

    /** The bottles are ready for another ingredient the minion carries and may use. */
    ADD_INGREDIENT {
        @Override
        boolean applies(BrewContext c) {
            return !c.ingredientPresent() && c.hasBottle() && c.pickSlot() >= 0;
        }

        @Override
        boolean run(BrewContext c) {
            ItemStack taken = c.minion.removeItem(c.pickSlot(), 1);
            if (taken.isEmpty()) {
                return false;
            }
            c.stand.setItem(BrewContext.INGREDIENT_SLOT, taken);
            return true;
        }
    },

    /**
     * Nothing more to add and the potions have an effect: they go to the minion's inventory.
     * Water / awkward potions are never taken out: they wait for an ingredient, so a missing item
     * can never make the minion empty the stand.
     */
    COLLECT {
        @Override
        boolean applies(BrewContext c) {
            return !c.ingredientPresent() && c.hasBottle() && c.pickSlot() < 0
                    && BrewRules.stageOf(c.bottle) == BrewRules.Stage.EFFECT_POTION
                    && c.canFit(c.bottle);
        }

        @Override
        boolean run(BrewContext c) {
            boolean any = false;
            for (int i = 0; i < BrewContext.BOTTLE_SLOTS; i++) {
                ItemStack potion = c.stand.getItem(i);
                if (potion.isEmpty() || BrewRules.stageOf(potion) != BrewRules.Stage.EFFECT_POTION) {
                    continue;
                }
                ItemStack remainder = c.minion.storeItemStack(potion.copy());
                c.stand.setItem(i, remainder);
                any |= remainder.getCount() != potion.getCount();
            }
            return any;
        }
    };

    private static final BrewStep[] ORDER = values();
    private static final boolean DEBUG = true;
    private static final Logger LOGGER = LogUtils.getLogger();

    abstract boolean applies(BrewContext context);

    abstract boolean run(BrewContext context);

    static @Nullable BrewStep next(BrewContext context) {
        for (BrewStep step : ORDER) {
            if (step.applies(context)) {
                return step;
            }
        }
        return null;
    }

    /** @return the single action the minion should do on {@code stand} right now, or {@code null}. */
    public static @Nullable BrewStep next(Level level, AbstractMinion minion, BrewingStandBlockEntity stand) {
        return next(new BrewContext(level, minion, stand));
    }

    /**
     * Executes {@link #next} on the stand at {@code pos}. Called once the minion is in range.
     *
     * @return {@code true} if something was done
     */
    public static boolean perform(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof BrewingStandBlockEntity stand)) {
            return false;
        }
        BrewContext context = new BrewContext(level, minion, stand);
        BrewStep step = next(context);
        if (DEBUG) {
            LOGGER.info("[Alchemist] {} at {} | bottle={} | ingredient={} | fuel={}",
                    step, pos, describe(context.bottle), describe(context.ingredient), describe(context.fuel));
        }
        if (step == null || !step.run(context)) {
            return false;
        }
        stand.setChanged();
        minion.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    private static ItemStack takeWaterBottle(AbstractMinion minion) {
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            if (BrewRules.isWaterBottle(minion.getItem(slot))) {
                ItemStack taken = minion.removeItem(slot, 1);
                if (!taken.isEmpty()) {
                    return taken;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static String describe(ItemStack stack) {
        return stack.isEmpty() ? "-" : stack + " " + stack.get(DataComponents.POTION_CONTENTS);
    }
}