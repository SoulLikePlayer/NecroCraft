package net.necrocraft.world.entity.ai.brain.sensor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.phys.AABB;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Brain replacement for the "scan" half of {@code HuntPreyGoal}: every 60 ticks
 * (same cadence as the old goal cooldown), looks for the closest living entity
 * whose type is in {@link AbstractMinion#getHuntableTargets()} and publishes it
 * as {@link ModMemoryModules#HUNT_PREY}.
 * <p>
 * The target itself is picked up by {@code HuntPreyBehavior}.
 */
public class HuntPreySensor extends Sensor<@NotNull AbstractMinion> {
    private static final int SCAN_INTERVAL_TICKS = 60;
    private static final float RANGE = 16.0F;
    private static final long MEMORY_TTL = 100L;

    public HuntPreySensor() {
        super(SCAN_INTERVAL_TICKS);
    }

    @Override
    public @NotNull Set<MemoryModuleType<?>> requires() {
        return Set.of(ModMemoryModules.HUNT_PREY.get());
    }

    @Override
    protected void doTick(@NotNull ServerLevel level, AbstractMinion minion) {
        Brain<@NotNull AbstractMinion> brain = minion.getBrain();
        Set<EntityType<?>> huntable = minion.getHuntableTargets();

        if (minion.isSedentary() || huntable.isEmpty() || minion.getTarget() != null) {
            brain.eraseMemory(ModMemoryModules.HUNT_PREY.get());
            return;
        }

        AABB area = minion.getBoundingBox().inflate(RANGE);
        List<LivingEntity> preys = level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && huntable.contains(entity.getType()));

        preys.stream()
                .min(Comparator.comparingDouble(minion::distanceToSqr))
                .ifPresentOrElse(
                        prey -> brain.setMemoryWithExpiry(ModMemoryModules.HUNT_PREY.get(), prey, MEMORY_TTL),
                        () -> brain.eraseMemory(ModMemoryModules.HUNT_PREY.get()));
    }
}