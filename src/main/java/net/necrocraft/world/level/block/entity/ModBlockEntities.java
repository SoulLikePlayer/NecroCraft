package net.necrocraft.world.level.block.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.level.block.ModBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NecroCraft.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PedestalBlockEntity>> PEDESTAL =
            BLOCK_ENTITIES.register("pedestal",
                    () -> new BlockEntityType<>(PedestalBlockEntity::new, ModBlock.PEDESTAL_BLOCK.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AltarBlockEntity>> ALTAR =
            BLOCK_ENTITIES.register("ritual_altar",
                    () -> new BlockEntityType<>(AltarBlockEntity::new, ModBlock.RITUAL_ALTAR_BLOCK.get()));

    private ModBlockEntities() {}
}