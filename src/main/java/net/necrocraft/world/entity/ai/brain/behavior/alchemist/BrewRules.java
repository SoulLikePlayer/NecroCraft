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
import net.necrocraft.world.entity.minion.MinionPermission;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Which ingredient goes where, and which permission it needs, as data.
 * <p>
 * The recipes always come from {@link PotionBrewing} (so other mods' recipes work);
 * this class only decides what the minion may use, per stage:
 * <ol>
 *     <li>water bottle: the base (nether wart),</li>
 *     <li>awkward/mundane/thick potion: an effect ingredient (anything not listed in {@code RULES}),</li>
 *     <li>effect potion: modifiers by rank, then inversion.</li>
 * </ol>
 * <table>
 *     <caption>Permission per ingredient</caption>
 *     <tr><th>Ingredient</th><th>Permission</th></tr>
 *     <tr><td>nether wart, effect ingredients</td><td>{@code CAN_BREW}</td></tr>
 *     <tr><td>redstone, glowstone</td><td>{@code CAN_BREWING_SUPERIOR_POTION}</td></tr>
 *     <tr><td>gunpowder</td><td>{@code CAN_BREWING_SPLASH_POTION}</td></tr>
 *     <tr><td>dragon's breath</td><td>{@code CAN_BREWING_LINGERING_POTION}</td></tr>
 *     <tr><td>fermented spider eye</td><td>{@code CAN_BREWING_INVERTED_POTION}</td></tr>
 * </table>
 * A new special ingredient is one line in {@code RULES}.
 */
public final class BrewRules {
    /** Role of an ingredient in the brewing chain. */
    public enum Role { BASE, EFFECT, MODIFIER, INVERSION }

    /** Progress of a bottle. */
    public enum Stage { WATER, BASE_POTION, EFFECT_POTION }

    /**
     * @param rank       lower = applied first; only meaningful within a stage
     * @param permission permission required to use the ingredient
     */
    private record IngredientRule(Item item, Role role, int rank, MinionPermission permission) { }

    /** First match wins; anything else is a {@link Role#EFFECT} ingredient. */
    private static final List<IngredientRule> RULES = List.of(
            new IngredientRule(Items.NETHER_WART, Role.BASE, 0, MinionPermission.CAN_BREW),

            new IngredientRule(Items.GUNPOWDER, Role.MODIFIER, 0, MinionPermission.CAN_BREWING_SPLASH_POTION),
            new IngredientRule(Items.REDSTONE, Role.MODIFIER, 1, MinionPermission.CAN_BREWING_SUPERIOR_POTION),
            new IngredientRule(Items.GLOWSTONE_DUST, Role.MODIFIER, 2, MinionPermission.CAN_BREWING_SUPERIOR_POTION),
            new IngredientRule(Items.DRAGON_BREATH, Role.MODIFIER, 3, MinionPermission.CAN_BREWING_LINGERING_POTION),

            new IngredientRule(Items.FERMENTED_SPIDER_EYE, Role.INVERSION, 4, MinionPermission.CAN_BREWING_INVERTED_POTION));

    /** Fallback rule; its {@code item} is never compared. */
    private static final IngredientRule EFFECT_INGREDIENT =
            new IngredientRule(Items.AIR, Role.EFFECT, 0, MinionPermission.CAN_BREW);

    private BrewRules() {
    }

    private static IngredientRule ruleOf(ItemStack stack) {
        for (IngredientRule rule : RULES) {
            if (stack.is(rule.item())) {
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
     * Candidates are filtered by role (what the potion is ready for), by the minion's permissions,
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
            if (!roleAllowedAt(stage, rule.role()) || !minion.hasPermission(rule.permission()) || !brewing.hasMix(bottle, stack)) {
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
            if (!minion.hasPermission(rule.permission())) {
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

    /** Stage of the bottle, or {@code null} if the stack is not a potion. */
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