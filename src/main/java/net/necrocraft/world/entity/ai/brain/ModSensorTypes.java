package net.necrocraft.world.entity.ai.brain;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.ai.brain.sensor.HuntPreySensor;
import net.necrocraft.world.entity.ai.brain.sensor.OwnerCombatSensor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

public final class ModSensorTypes {
    public static final DeferredRegister<SensorType<?>> SENSOR_TYPES =
            DeferredRegister.create(Registries.SENSOR_TYPE, NecroCraft.MODID);

    public static final DeferredHolder<@NotNull SensorType<?>, SensorType<OwnerCombatSensor>> OWNER_COMBAT =
            SENSOR_TYPES.register("owner_combat", () -> new SensorType<>(OwnerCombatSensor::new));

    public static final DeferredHolder<@NotNull SensorType<?>, SensorType<HuntPreySensor>> HUNT_PREY =
            SENSOR_TYPES.register("hunt_prey", () -> new SensorType<>(HuntPreySensor::new));
    private ModSensorTypes() {}
}