package net.necrocraft.world.level.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.level.block.ritual.AltarBlock;
import net.necrocraft.world.level.block.ritual.PedestalBlock;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

public class ModBlock {
    public static DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(NecroCraft.MODID);

    public static final DeferredBlock<@NotNull Block> SOUL_CARVING_TABLE_BLOCK = BLOCKS.registerBlock(
            "soul_carving_block",
            SoulCarvingTableBlock::new,
            props -> props
    );

    public static final DeferredBlock<@NotNull Block> PEDESTAL_BLOCK = BLOCKS.registerBlock(
            "pedestal",
            PedestalBlock::new
    );

    public static final DeferredBlock<@NotNull Block> RITUAL_ALTAR_BLOCK = BLOCKS.registerBlock(
            "ritual_altar",
            AltarBlock::new
    );
}