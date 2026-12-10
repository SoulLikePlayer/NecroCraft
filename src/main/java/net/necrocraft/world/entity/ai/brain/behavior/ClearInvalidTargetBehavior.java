package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Replaces what {@code TargetGoal#canContinueToUse}/{@code stop} used to do for
 * targets chosen by the brain: drops the target when it dies, becomes
 * unattackable, allied, or leaves follow range.
 * <p>
 * Only touches targets the brain itself set (memory present). If another
 * target goal (HuntPrey, Nemesis...) replaced {@code Mob#getTarget} in the
 * meantime, the stale memory is erased without clearing their target.
 */
public class ClearInvalidTargetBehavior extends Behavior<@NotNull AbstractMinion> {

    public ClearInvalidTargetBehavior() {
        super(Map.of(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT), 1);
    }

    @Override
    protected boolean checkExtraStartConditions(@NotNull ServerLevel level, AbstractMinion minion) {
        Brain<@NotNull AbstractMinion> brain = minion.getBrain();
        LivingEntity remembered = brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
        return remembered == null
                || minion.getTarget() != remembered
                || !isStillValid(minion, remembered);
    }

    @Override
    protected void start(ServerLevel level, AbstractMinion minion, long gameTime) {
        Brain<AbstractMinion> brain = minion.getBrain();
        LivingEntity remembered = brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
        if (remembered != null && minion.getTarget() == remembered) {
            minion.setTarget(null);
        }
        brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    private static boolean isStillValid(AbstractMinion minion, LivingEntity target) {
        double followRange = minion.getAttributeValue(Attributes.FOLLOW_RANGE);
        return target.isAlive()
                && minion.canAttack(target)
                && !minion.isAlliedTo(target)
                && minion.distanceToSqr(target) <= followRange * followRange;
    }
}