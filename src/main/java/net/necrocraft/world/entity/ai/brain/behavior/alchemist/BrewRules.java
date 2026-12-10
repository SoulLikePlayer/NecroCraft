package net.necrocraft.world.entity.ai.brain.behavior.alchemist;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/**
 * Everything the alchemist knows about <i>which ingredient goes where</i>, as data.
 * <p>
 * The recipes themselves always come from {@link PotionBrewing} (so other mods' recipes work);
 * this class only decides which ingredients the minion is willing and allowed to use, per stage:
 * <ol>
 *     <li>water bottle: only the <i>base</i> (nether wart),</li>
 *     <li>awkward/mundane/thick potion: only an <i>effect</i> ingredient (anything not listed in {@link #RULES}),</li>
 *     <li>effect potion: <i>modifiers</i> by rank (glowstone, redstone, gunpowder, dragon's breath).</li>
 * </ol>
 * <b>To evolve</b>: a new special ingredient is one line in {@link #RULES}; gating an ingredient behind a
 * permission or a profession level is its {@code usableBy} predicate (see redstone/gunpowder and inversion).
 */
public final class BrewRules {
    /**
     * Whether fermented spider eye (corruption: speed -&gt; slowness, healing -&gt; harming...)
     * may be used on finished effect potions. Off by default: it would silently invert a potion
     * the owner meant to keep. Replace by a permission check in the {@link #RULES} entry when it exists.
     */
    public static final boolean ALLOW_INVERSION = false;

    public enum Role { BASE, EFFECT, MODIFIER, INVERSION }

    public enum Stage { WATER, BASE_POTION, EFFECT_POTION }

    /**
     * @param rank     lower = applied first; only meaningful between modifiers
     * @param usableBy per-minion gate (advanced job, permission...)
     */
    private record IngredientRule(Predicate<ItemStack> matches, Role role, int rank,
                                  Predicate<AbstractMinion> usableBy) { }

    private static final Predicate<AbstractMinion> ANYONE = m -> true;

    /** First match wins. Anything that matches nothing is an {@link Role#EFFECT} ingredient. */
    private static final List<IngredientRule> RULES = List.of(
            rule(Items.NETHER_WART, Role.BASE, 0, ANYONE),
            rule(Items.GLOWSTONE_DUST, Role.MODIFIER, 0, ANYONE),
            rule(Items.REDSTONE, Role.MODIFIER, 1, AbstractMinion::hasAdvancedJob),
            rule(Items.GUNPOWDER, Role.MODIFIER, 2, AbstractMinion::hasAdvancedJob),
            rule(Items.DRAGON_BREATH, Role.MODIFIER, 3, ANYONE),
            rule(Items.FERMENTED_SPIDER_EYE, Role.INVERSION, 4, m -> ALLOW_INVERSION));

    private static final IngredientRule EFFECT_INGREDIENT = new IngredientRule(s -> true, Role.EFFECT, 0, ANYONE);

    private BrewRules() {
    }

    private static IngredientRule rule(Item item, Role role, int rank, Predicate<AbstractMinion> usableBy) {
        return new IngredientRule(stack -> stack.is(item), role, rank, usableBy);
    }

    private static IngredientRule ruleOf(ItemStack stack) {
        for (IngredientRule rule : RULES) {
            if (rule.matches().test(stack)) {
                return rule;
            }
        }
        return EFFECT_INGREDIENT;
    }

    public static Role roleOf(ItemStack stack) {
        return ruleOf(stack).role();
    }

    private static boolean roleAllowedAt(Stage stage, Role role) {
        return switch (stage) {
            case WATER -> role == Role.BASE;
            case BASE_POTION -> role == Role.EFFECT;
            case EFFECT_POTION -> role == Role.MODIFIER || role == Role.INVERSION;
        };
    }

    /**
     * Picks the next ingredient slot in the minion's inventory for {@code bottle}, or -1.
     * Candidates are filtered by role (what the potion is ready for), by what the minion may use,
     * then by rank, then by inventory order.
     */
    static int pickIngredientSlot(PotionBrewing brewing, AbstractMinion minion, ItemStack bottle) {
        Stage stage = stageOf(bottle);
        if (stage == null) {
            return -1;
        }
        int best = -1;
        int bestRank = Integer.MAX_VALUE;
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            IngredientRule rule = ruleOf(stack);
            if (!roleAllowedAt(stage, rule.role()) || !rule.usableBy().test(minion) || !brewing.hasMix(bottle, stack)) {
                continue;
            }
            if (rule.rank() < bestRank) {
                best = slot;
                bestRank = rule.rank();
            }
        }
        return best;
    }

    /** A batch is worth starting only if water -> awkward -> some effect is fully possible. */
    static boolean canStartBatch(Level level, AbstractMinion minion) {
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
            IngredientRule rule = ruleOf(stack);
            if (!rule.usableBy().test(minion)) {
                continue;
            }
            if (rule.role() == Role.BASE && brewing.hasMix(water, stack)) {
                hasBase = true;
            } else if (rule.role() == Role.EFFECT && brewing.hasMix(awkward, stack)) {
                hasEffect = true;
            }
        }
        return hasWater && hasBase && hasEffect;
    }

    public static @Nullable Stage stageOf(ItemStack potion) {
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
}