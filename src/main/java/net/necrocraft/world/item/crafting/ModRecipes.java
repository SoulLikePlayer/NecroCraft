package net.necrocraft.world.item.crafting;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.necrocraft.core.NecroCraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, NecroCraft.MODID);

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, NecroCraft.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<PedestalRitualRecipe>> PEDESTAL_RITUAL_TYPE =
            TYPES.register("pedestal_ritual", id -> RecipeType.<PedestalRitualRecipe>simple(id));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PedestalRitualRecipe>> PEDESTAL_RITUAL_SERIALIZER =
            SERIALIZERS.register("pedestal_ritual", () -> new RecipeSerializer<>(PedestalRitualRecipe.CODEC, PedestalRitualRecipe.STREAM_CODEC));

    private ModRecipes() {}
}