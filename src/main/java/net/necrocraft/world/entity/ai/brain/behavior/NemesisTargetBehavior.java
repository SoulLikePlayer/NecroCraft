package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.necrocraft.world.entity.minion.AbstractMinion;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Brain port of the former {@code NemesisHurtTargetGoal}: a corrupted
 * ({@link AbstractMinion#getNemesis()}) minion that has no attack target
 * picks the nearest living entity around it (owner and other minions included)
 * and goes after it.
 * <p>
 * Runs for a single tick (default {@link Behavior#canStillUse} is {@code false}),
 * and re-scans at most every {@link #SCAN_INTERVAL} ticks.
 */
public class NemesisTargetBehavior extends Behavior<AbstractMinion> {
    private static final double SEARCH_RADIUS = 16.0D;
    private static final int SCAN_INTERVAL = 10;

    private int nextScanTick;

    public NemesisTargetBehavior() {
        super(Map.of(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_ABSENT));
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, AbstractMinion minion) {
        if (!minion.getNemesis() || minion.tickCount < this.nextScanTick) {
            return false;
        }
        this.nextScanTick = minion.tickCount + SCAN_INTERVAL;
        return true;
    }

    @Override
    protected void start(ServerLevel level, AbstractMinion minion, long gameTime) {
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                minion.getBoundingBox().inflate(SEARCH_RADIUS),
                entity -> entity != minion
                        && entity.isAlive()
                        && !entity.isInvulnerable());

        candidates.stream()
                .min(Comparator.comparingDouble(entity -> minion.distanceToSqr(entity)))
                .ifPresent(nearest -> {
                    minion.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, nearest);
                    minion.setTarget(nearest);
                });
    }
}