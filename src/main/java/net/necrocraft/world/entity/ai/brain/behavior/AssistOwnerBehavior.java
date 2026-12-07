package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.minion.AbstractMinion;

import java.util.Map;
import java.util.Optional;

/**
 * Brain replacement for the "action" half of the two Summoner*TargetGoal:
 * turns an {@code OWNER_ATTACKER} / {@code OWNER_VICTIM} memory into an attack target.
 * Defending the owner (attacker) wins over assisting them (victim), same as the
 * old goal priorities (1 vs 2).
 * <p>
 * Migration bridge: the target is written both to {@code ATTACK_TARGET} (brain)
 * and to {@code Mob#setTarget} (still read by the Melee/Bow/Spear goals).
 */
public class AssistOwnerBehavior extends Behavior<AbstractMinion> {

    public AssistOwnerBehavior() {
        super(Map.of(), 1);
    }

    private static Optional<LivingEntity> pickTarget(Brain<AbstractMinion> brain) {
        Optional<LivingEntity> attacker = brain.getMemory(ModMemoryModules.OWNER_ATTACKER.get());
        return attacker.isPresent() ? attacker : brain.getMemory(ModMemoryModules.OWNER_VICTIM.get());
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, AbstractMinion minion) {
        return !minion.getNemesis() && pickTarget(minion.getBrain()).isPresent();
    }

    @Override
    protected void start(ServerLevel level, AbstractMinion minion, long gameTime) {
        Brain<AbstractMinion> brain = minion.getBrain();
        pickTarget(brain).ifPresent(target -> {
            brain.setMemory(MemoryModuleType.ATTACK_TARGET, target);
            minion.setTarget(target);
        });
        brain.eraseMemory(ModMemoryModules.OWNER_ATTACKER.get());
        brain.eraseMemory(ModMemoryModules.OWNER_VICTIM.get());
    }
}