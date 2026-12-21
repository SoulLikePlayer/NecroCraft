package net.necrocraft.world.item.crafting;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.List;

public record RitualInput(ItemStack center, List<ItemStack> offerings, boolean awakened, float soul) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return index == 0 ? center : offerings.get(index - 1);
    }

    @Override
    public int size() {
        return 1 + offerings.size();
    }
}