package net.necrocraft.tags;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.necrocraft.core.NecroCraft;
import org.jetbrains.annotations.NotNull;

public class ModEntityTags {
    public static final TagKey<@NotNull EntityType<?>> SOUL_OF_UNDEAD_NO_EFFECT = create("soul_of_undead_no_effect");
    public static final TagKey<@NotNull EntityType<?>> FRIENDLY_WARDEN = create("friendly_warden");

    private static TagKey<@NotNull EntityType<?>> create(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(NecroCraft.MODID, name));
    }
}
