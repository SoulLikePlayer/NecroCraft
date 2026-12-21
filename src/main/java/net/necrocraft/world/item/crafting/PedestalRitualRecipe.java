package net.necrocraft.world.item.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public record PedestalRitualRecipe(
        Ingredient center,
        List<Offering> offerings,
        boolean awakening,
        ItemStackTemplate result,
        boolean keepCenterComponents,
        float soul
) implements Recipe<RitualInput> {

    public static final int MAX_OFFERINGS = 32;

    public record Offering(Ingredient ingredient, int count) {
        public static final Codec<Offering> CODEC = RecordCodecBuilder.create(i -> i.group(
                Ingredient.CODEC.fieldOf("ingredient").forGetter(Offering::ingredient),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(Offering::count)
        ).apply(i, Offering::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, Offering> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, Offering::ingredient,
                ByteBufCodecs.VAR_INT, Offering::count,
                Offering::new
        );
    }

    public static final MapCodec<PedestalRitualRecipe> CODEC = RecordCodecBuilder.<PedestalRitualRecipe>mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("center").forGetter(PedestalRitualRecipe::center),
            Offering.CODEC.listOf(1, MAX_OFFERINGS).fieldOf("offerings").forGetter(PedestalRitualRecipe::offerings),
            Codec.BOOL.optionalFieldOf("awakening", false).forGetter(PedestalRitualRecipe::awakening),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(PedestalRitualRecipe::result),
            Codec.BOOL.optionalFieldOf("keep_center_components", false).forGetter(PedestalRitualRecipe::keepCenterComponents),
            ExtraCodecs.NON_NEGATIVE_FLOAT.optionalFieldOf("soul", 0f).forGetter(PedestalRitualRecipe::soul)
    ).apply(i, PedestalRitualRecipe::new)).validate(PedestalRitualRecipe::validate);

    public static final StreamCodec<@NotNull RegistryFriendlyByteBuf, @NotNull PedestalRitualRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, PedestalRitualRecipe::center,
            Offering.STREAM_CODEC.apply(ByteBufCodecs.list()), PedestalRitualRecipe::offerings,
            ByteBufCodecs.BOOL, PedestalRitualRecipe::awakening,
            ItemStackTemplate.STREAM_CODEC, PedestalRitualRecipe::result,
            ByteBufCodecs.BOOL, PedestalRitualRecipe::keepCenterComponents,
            ByteBufCodecs.FLOAT, PedestalRitualRecipe::soul,
            PedestalRitualRecipe::new
    );

    private List<Ingredient> flatten() {
        List<Ingredient> list = new ArrayList<>();
        for (Offering o : offerings) {
            for (int i = 0; i < o.count(); i++) list.add(o.ingredient());
        }
        return list;
    }

    @Override
    public boolean matches(RitualInput input, Level level) {
        if (awakening && !input.awakened()) return false;
        if (input.soul() < soul) return false;
        if (!center.test(input.center())) return false;
        return RecipeMatcher.findMatches(input.offerings(), flatten()) != null;
    }

    @Override
    public ItemStack assemble(RitualInput input) {
        ItemStack out = new ItemStack(result.item(), result.count());
        if (keepCenterComponents) {
            out.applyComponents(input.center().getComponentsPatch());
        }
        out.applyComponents(result.components());
        return out;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<PedestalRitualRecipe> getSerializer() {
        return ModRecipes.PEDESTAL_RITUAL_SERIALIZER.get();
    }

    @Override
    public RecipeType<PedestalRitualRecipe> getType() {
        return ModRecipes.PEDESTAL_RITUAL_TYPE.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    private static DataResult<PedestalRitualRecipe> validate(PedestalRitualRecipe r) {
        int total = r.offerings().stream().mapToInt(Offering::count).sum();
        if (total > MAX_OFFERINGS) {
            return DataResult.error(() -> "Too many offerings: " + total + " (max " + MAX_OFFERINGS + ")");
        }
        return DataResult.success(r);
    }
}