package net.necrocraft.world.entity.ai.brain.sensor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * Brain replacement for the "detection" half of {@code SummonerHurtByTargetGoal}
 * and {@code SummonerHurtTargetGoal}: watches the owner's last-hurt /
 * last-hurt-by timestamps and publishes the entity involved as a memory.
 * <p>
 * A sensor instance is created per brain, so keeping the timestamps as fields is safe.
 */
public class OwnerCombatSensor extends Sensor<@NotNull AbstractMinion> {
    private static final long MEMORY_TTL = 100L;

    private int lastHurtByTimestamp;
    private int lastHurtTimestamp;

    public OwnerCombatSensor() {
        super(1);
    }

    @Override
    public Set<MemoryModuleType<?>> requires() {
        return Set.of(ModMemoryModules.OWNER_ATTACKER.get(), ModMemoryModules.OWNER_VICTIM.get());
    }

    @Override
    protected void doTick(ServerLevel level, AbstractMinion minion) {
        Brain<AbstractMinion> brain = minion.getBrain();
        LivingEntity owner = minion.getOwner();

        if (owner == null || minion.getNemesis() || minion.isSedentary()) {
            brain.eraseMemory(ModMemoryModules.OWNER_ATTACKER.get());
            brain.eraseMemory(ModMemoryModules.OWNER_VICTIM.get());
            return;
        }

        int hurtByTs = owner.getLastHurtByMobTimestamp();
        if (hurtByTs != this.lastHurtByTimestamp) {
            LivingEntity attacker = owner.getLastHurtByMob();
            if (canAttack(level, minion, attacker)) {
                brain.setMemoryWithExpiry(ModMemoryModules.OWNER_ATTACKER.get(), attacker, MEMORY_TTL);
                this.lastHurtByTimestamp = hurtByTs;
            }
        }

        int hurtTs = owner.getLastHurtMobTimestamp();
        if (hurtTs != this.lastHurtTimestamp) {
            LivingEntity victim = owner.getLastHurtMob();
            if (canAttack(level, minion, victim)) {
                brain.setMemoryWithExpiry(ModMemoryModules.OWNER_VICTIM.get(), victim, MEMORY_TTL);
                this.lastHurtTimestamp = hurtTs;
            }
        }
    }

    private static boolean canAttack(ServerLevel level, AbstractMinion minion, LivingEntity target) {
        return target != null
                && minion.canAttack(target)
                && TargetingConditions.DEFAULT.test(level, minion, target);
    }
}