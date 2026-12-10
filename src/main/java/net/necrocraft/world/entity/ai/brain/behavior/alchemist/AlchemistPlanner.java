package net.necrocraft.world.entity.ai.brain.behavior.alchemist;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Shared "alchemy brain" used by {@link BrewPotionsBehavior}.
 * <p>
 * <b>Stateless by design</b>: the brewing stand is the single source of truth. Every pass
 * re-reads what is really inside it ({@link #nextStep}) and performs exactly one action
 * ({@link #performStep}), so the player touching the stand, a destroyed stand or a reloaded
 * world never leave the minion in an inconsistent state.
 * <p>
 * Vanilla stand layout: slots 0-2 = bottles, slot 3 = ingredient, slot 4 = blaze powder.
 * The ingredient slot is emptied by vanilla when a brew completes, so
 * "ingredient slot non-empty and compatible" means "brewing in progress".
 * <p>
 * <b>Recipe rules</b> (the recipes themselves always come from {@link PotionBrewing}, so
 * other mods' recipes work too). Starting from water bottles, the minion walks the chain
 * water -&gt; awkward -&gt; effect -&gt; modifiers, using only what it carries:
 * <ol>
 *     <li>water bottle: only the <i>base</i> (nether wart),</li>
 *     <li>awkward potion: only an <i>effect</i> ingredient; the first one found in the
 *     inventory fixes the recipe,</li>
 *     <li>effect potion: <i>modifiers</i>, in this order: glowstone, redstone, gunpowder,
 *     dragon's breath (glowstone and redstone exclude each other in vanilla anyway),</li>
 *     <li>when nothing applies any more <i>and the potions have an effect</i>, they go back into the
 *     minion's inventory. Water / awkward potions are never taken out: they just wait for an
 *     ingredient, so a missing item can never make the minion empty the stand.</li>
 * </ol>
 * A new batch is only started if a whole useful chain is possible (water + nether wart +
 * at least one effect ingredient), so the minion never ends up with a pile of awkward potions.
 */
public final class AlchemistPlanner {
    /**
     * Whether fermented spider eye (corruption: speed -&gt; slowness, healing -&gt; harming...)
     * may be used on finished effect potions. Off by default: it would silently
     * invert a potion the owner meant to keep.
     */
    public static final boolean ALLOW_INVERSION = false;

    /** Logs every step the minion performs on a stand (turn off once the behavior is validated). */
    private static final boolean DEBUG = true;
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int BOTTLE_SLOTS = 3;
    private static final int INGREDIENT_SLOT = 3;
    private static final int FUEL_SLOT = 4;

    public enum Step {
        NONE,
        ADD_FUEL,
        ADD_BOTTLES,
        ADD_INGREDIENT,
        COLLECT,
        RETRIEVE_INGREDIENT
    }

    private enum Role { BASE, EFFECT, MODIFIER, INVERSION }

    private enum Stage { WATER, BASE_POTION, EFFECT_POTION }

    private record Pick(int slot) { }

    private AlchemistPlanner() {
    }

    /** @return the single action the minion should do on {@code stand} right now. */
    public static Step nextStep(Level level, AbstractMinion minion, BrewingStandBlockEntity stand) {
        PotionBrewing brewing = level.potionBrewing();
        ItemStack ingredient = stand.getItem(INGREDIENT_SLOT);
        ItemStack fuel = stand.getItem(FUEL_SLOT);
        boolean hasBlaze = minion.hasItem(Items.BLAZE_POWDER);

        if (!ingredient.isEmpty()) {
            if (isBrewing(brewing, stand, ingredient)) {
                return fuel.isEmpty() && hasBlaze ? Step.ADD_FUEL : Step.NONE;
            }
            return onlyFinishedPotions(stand) && canFit(minion, ingredient)
                    ? Step.RETRIEVE_INGREDIENT : Step.NONE;
        }

        ItemStack bottle = firstBottle(stand);
        if (bottle.isEmpty()) {
            if (!canStartBatch(level, minion) || (fuel.isEmpty() && !hasBlaze)) {
                return Step.NONE;
            }
            return fuel.isEmpty() ? Step.ADD_FUEL : Step.ADD_BOTTLES;
        }

        if (pickIngredient(brewing, minion, bottle) != null) {
            return fuel.isEmpty() && hasBlaze ? Step.ADD_FUEL : Step.ADD_INGREDIENT;
        }
        return stageOf(bottle) == Stage.EFFECT_POTION && canFit(minion, bottle)
                ? Step.COLLECT : Step.NONE;
    }

    /**
     * Picks the next ingredient for a potion, or {@code null}. Candidates are filtered by
     * role (what the potion is ready for), then by rank, then by inventory order.
     */
    private static @Nullable Pick pickIngredient(PotionBrewing brewing, AbstractMinion minion, ItemStack bottle) {
        Stage stage = stageOf(bottle);
        if (stage == null) {
            return null;
        }
        boolean advanced = minion.hasAdvancedJob();
        Pick best = null;
        int bestRank = Integer.MAX_VALUE;
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (stack.isEmpty() || !allowed(stage, roleOf(stack)) || !brewing.hasMix(bottle, stack)) {
                continue;
            }

            if(!advanced && requiresAdvancedJob(stack)){
                continue;
            }

            int rank = rankOf(stack);
            if (rank < bestRank) {
                best = new Pick(slot);
                bestRank = rank;
            }
        }
        return best;
    }

    /** A batch is worth starting only if water -> awkward -> some effect is fully possible. */
    private static boolean canStartBatch(Level level, AbstractMinion minion) {
        PotionBrewing brewing = level.potionBrewing();
        ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);

        boolean hasWater = false;
        boolean hasBase = false;
        boolean hasEffect = false;
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (isWaterBottle(stack)) {
                hasWater = true;
                continue;
            }
            Role role = roleOf(stack);
            if (role == Role.BASE && brewing.hasMix(water, stack)) {
                hasBase = true;
            } else if (role == Role.EFFECT && brewing.hasMix(awkward, stack)) {
                hasEffect = true;
            }
        }
        return hasWater && hasBase && hasEffect;
    }

    private static boolean isBrewing(PotionBrewing brewing, BrewingStandBlockEntity stand, ItemStack ingredient) {
        for (int i = 0; i < BOTTLE_SLOTS; i++) {
            if (brewing.hasMix(stand.getItem(i), ingredient)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Executes {@link #nextStep} on the stand at {@code pos}. Called once the minion is in range.
     *
     * @return {@code true} if something was done
     */
    public static boolean performStep(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof BrewingStandBlockEntity stand)) {
            return false;
        }
        Step step = nextStep(level, minion, stand);
        if (DEBUG) {
            LOGGER.info("[Alchemist] {} at {} | bottle={} | ingredient={} | fuel={}",
                    step, pos, describe(firstBottle(stand)), describe(stand.getItem(INGREDIENT_SLOT)),
                    describe(stand.getItem(FUEL_SLOT)));
        }
        boolean done = switch (step) {
            case NONE -> false;
            case ADD_FUEL -> addFuel(minion, stand);
            case ADD_BOTTLES -> addBottles(minion, stand);
            case ADD_INGREDIENT -> addIngredient(level, minion, stand);
            case COLLECT -> collect(minion, stand);
            case RETRIEVE_INGREDIENT -> retrieveIngredient(minion, stand);
        };
        if (done) {
            stand.setChanged();
            minion.swing(InteractionHand.MAIN_HAND);
        }
        return done;
    }

    private static boolean addFuel(AbstractMinion minion, BrewingStandBlockEntity stand) {
        if (!minion.consumeItem(Items.BLAZE_POWDER, 1)) {
            return false;
        }
        stand.setItem(FUEL_SLOT, new ItemStack(Items.BLAZE_POWDER));
        return true;
    }

    private static boolean addBottles(AbstractMinion minion, BrewingStandBlockEntity stand) {
        boolean any = false;
        for (int i = 0; i < BOTTLE_SLOTS; i++) {
            ItemStack bottle = takeWaterBottle(minion);
            if (bottle.isEmpty()) {
                break;
            }
            stand.setItem(i, bottle);
            any = true;
        }
        return any;
    }

    private static boolean addIngredient(Level level, AbstractMinion minion, BrewingStandBlockEntity stand) {
        Pick pick = pickIngredient(level.potionBrewing(), minion, firstBottle(stand));
        if (pick == null) {
            return false;
        }
        ItemStack taken = minion.removeItem(pick.slot(), 1);
        if (taken.isEmpty()) {
            return false;
        }
        stand.setItem(INGREDIENT_SLOT, taken);
        return true;
    }

    /** Moves the finished potions into the minion's inventory (what does not fit stays in the stand). */
    private static boolean collect(AbstractMinion minion, BrewingStandBlockEntity stand) {
        boolean any = false;
        for (int i = 0; i < BOTTLE_SLOTS; i++) {
            ItemStack bottle = stand.getItem(i);
            if (bottle.isEmpty() || stageOf(bottle) != Stage.EFFECT_POTION) {
                continue;
            }
            ItemStack remainder = minion.storeItemStack(bottle.copy());
            stand.setItem(i, remainder);
            any |= remainder.getCount() != bottle.getCount();
        }
        return any;
    }

    private static boolean retrieveIngredient(AbstractMinion minion, BrewingStandBlockEntity stand) {
        ItemStack ingredient = stand.getItem(INGREDIENT_SLOT);
        ItemStack remainder = minion.storeItemStack(ingredient.copy());
        stand.setItem(INGREDIENT_SLOT, remainder);
        return remainder.getCount() != ingredient.getCount();
    }

    private static boolean allowed(Stage stage, Role role) {
        return switch (stage) {
            case WATER -> role == Role.BASE;
            case BASE_POTION -> role == Role.EFFECT;
            case EFFECT_POTION -> role == Role.MODIFIER || (ALLOW_INVERSION && role == Role.INVERSION);
        };
    }

    private static Role roleOf(ItemStack stack) {
        if (stack.is(Items.NETHER_WART)) {
            return Role.BASE;
        }
        if (stack.is(Items.FERMENTED_SPIDER_EYE)) {
            return Role.INVERSION;
        }
        if (stack.is(Items.GLOWSTONE_DUST) || stack.is(Items.REDSTONE)
                || stack.is(Items.GUNPOWDER) || stack.is(Items.DRAGON_BREATH)) {
            return Role.MODIFIER;
        }
        return Role.EFFECT;
    }

    /** Lower = applied first. Only meaningful between modifiers; everything else ties at 0. */
    private static int rankOf(ItemStack stack) {
        if (stack.is(Items.GLOWSTONE_DUST)) {
            return 0;
        }
        if (stack.is(Items.REDSTONE)) {
            return 1;
        }
        if (stack.is(Items.GUNPOWDER)) {
            return 2;
        }
        if (stack.is(Items.DRAGON_BREATH)) {
            return 3;
        }
        if (stack.is(Items.FERMENTED_SPIDER_EYE)) {
            return 4;
        }
        return 0;
    }

    private static @Nullable Stage stageOf(ItemStack potion) {
        PotionContents contents = potion.get(DataComponents.POTION_CONTENTS);
        if (contents == null) {
            return null;
        }
        if (contents.is(Potions.WATER)) {
            return potion.is(Items.POTION) ? Stage.WATER : Stage.BASE_POTION;
        }
        if (contents.is(Potions.AWKWARD) || contents.is(Potions.MUNDANE) || contents.is(Potions.THICK)) {
            return Stage.BASE_POTION;
        }
        return Stage.EFFECT_POTION;
    }

    public static boolean isWaterBottle(ItemStack stack) {
        return stageOf(stack) == Stage.WATER;
    }

    /** {@code true} if the stand holds no bottle that could still be brewed further. */
    private static boolean onlyFinishedPotions(BrewingStandBlockEntity stand) {
        for (int i = 0; i < BOTTLE_SLOTS; i++) {
            ItemStack stack = stand.getItem(i);
            if (!stack.isEmpty() && stageOf(stack) != Stage.EFFECT_POTION) {
                return false;
            }
        }
        return true;
    }

    private static String describe(ItemStack stack) {
        return stack.isEmpty() ? "-" : stack + " " + stack.get(DataComponents.POTION_CONTENTS);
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

    private static ItemStack takeWaterBottle(AbstractMinion minion) {
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            if (isWaterBottle(minion.getItem(slot))) {
                ItemStack taken = minion.removeItem(slot, 1);
                if (!taken.isEmpty()) {
                    return taken;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    /** Non-mutating "would {@code stack} (at least partly) fit" check. */
    private static boolean canFit(AbstractMinion minion, ItemStack stack) {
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

    private static boolean requiresAdvancedJob(ItemStack stack) {
        return stack.is(Items.REDSTONE) || stack.is(Items.GUNPOWDER);
    }
}