package net.necrocraft.world.entity.ai.brain.behavior.hunter;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.ai.brain.behavior.AssistOwnerBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Brain replacement for the "action" half of {@code HuntPreyGoal}: when the
 * sensor published a prey and the minion has no target, adopt it.
 * <p>
 * Must be registered <b>after</b> {@link AssistOwnerBehavior} in the CORE
 * activity: defending / assisting the owner wins over hunting, and the
 * {@code getTarget() == null} check below then naturally skips the hunt.
 * <p>
 * Migration bridge: target written to both {@code ATTACK_TARGET} and {@code Mob#setTarget}.
 */
public class HuntPreyBehavior extends Behavior<@NotNull AbstractMinion> {

    public HuntPreyBehavior() {
        super(Map.of(ModMemoryModules.HUNT_PREY.get(), MemoryStatus.VALUE_PRESENT), 1);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, AbstractMinion minion) {
        return !minion.isSedentary() && minion.getTarget() == null;
    }

    @Override
    protected void start(ServerLevel level, AbstractMinion minion, long gameTime) {
        Brain<@NotNull AbstractMinion> brain = minion.getBrain();
        LivingEntity prey = brain.getMemory(ModMemoryModules.HUNT_PREY.get()).orElse(null);
        if (prey != null && prey.isAlive()) {
            brain.setMemory(MemoryModuleType.ATTACK_TARGET, prey);
            minion.setTarget(prey);
        }
        brain.eraseMemory(ModMemoryModules.HUNT_PREY.get());
    }
}