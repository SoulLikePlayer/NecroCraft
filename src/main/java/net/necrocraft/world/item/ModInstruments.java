package net.necrocraft.world.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Instrument;
import net.necrocraft.core.NecroCraft;

public final class ModInstruments {
    public static final ResourceKey<Instrument> RIMEBREAKER_TUSK = ResourceKey.create(
            Registries.INSTRUMENT,
            Identifier.fromNamespaceAndPath(NecroCraft.MODID, "rimebreaker_tusk"));

    private ModInstruments() {}
}
