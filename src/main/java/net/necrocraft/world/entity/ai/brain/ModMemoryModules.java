package net.necrocraft.world.entity.ai.brain;

import ca.weblite.objc.Proxy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.necrocraft.core.NecroCraft;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Custom brain memories. No codec ({@code Optional.empty()}) = never persisted:
 * they are cheap runtime facts rebuilt by the sensors every tick.
 */
public final class ModMemoryModules {
    public static final DeferredRegister<MemoryModuleType<?>> MEMORY_MODULES =
            DeferredRegister.create(Registries.MEMORY_MODULE_TYPE, NecroCraft.MODID);

    public static final DeferredHolder<@NotNull MemoryModuleType<?>, @NotNull MemoryModuleType<LivingEntity>> OWNER_ATTACKER =
            MEMORY_MODULES.register("owner_attacker", () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<@NotNull MemoryModuleType<?>, @NotNull MemoryModuleType<LivingEntity>> OWNER_VICTIM =
            MEMORY_MODULES.register("owner_victim", () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<@NotNull MemoryModuleType<?>, @NotNull MemoryModuleType<@NotNull LivingEntity>> HUNT_PREY =
            MEMORY_MODULES.register("hunt_prey", () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<@NotNull MemoryModuleType<?>, @NotNull MemoryModuleType<Unit>> WORKING =
            MEMORY_MODULES.register("working", () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<@NotNull MemoryModuleType<?>, @NotNull MemoryModuleType<BlockPos>> HEARD_POSITION =
            MEMORY_MODULES.register("heard_position", () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<@NotNull MemoryModuleType<?>, @NotNull MemoryModuleType<Unit>> INVESTIGATING =
            MEMORY_MODULES.register("investigating", () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<@NotNull MemoryModuleType<?>, @NotNull MemoryModuleType<SeedChestMemory>> SEED_CHESTS =
            MEMORY_MODULES.register("seed_chests", () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<@NotNull MemoryModuleType<?>, @NotNull MemoryModuleType<SeedChestMemory>> BONE_MEAL_CHESTS =
            MEMORY_MODULES.register("bone_meal_chests", () -> new MemoryModuleType<>(Optional.empty()));

    private ModMemoryModules() {}
}