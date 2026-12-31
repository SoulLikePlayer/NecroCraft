package net.necrocraft.world.entity.monster;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.necrocraft.world.entity.monster.skeleton.Huntsman;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;

/**
 * Base des monstres pouvant être sauvages ou invoqués par un maître.
 */
public abstract class AbstractSummonedMonster extends Monster implements OwnableEntity {

    protected static final int PERMANENT = -1;

    private @Nullable EntityReference<LivingEntity> owner;
    private boolean wild = true;
    private int lifetime = PERMANENT;

    protected AbstractSummonedMonster(EntityType<? extends @NotNull AbstractSummonedMonster> type, Level level) {
        super(type, level);
    }

    public void setMaster(LivingEntity master) {
        this.owner = EntityReference.of(master);
        this.wild = master instanceof Huntsman;
    }

    public void setLifetime(int ticks) {
        this.lifetime = ticks;
    }

    public boolean isWild() {
        return this.wild;
    }

    public boolean isSummoned() {
        return this.owner != null;
    }

    @Override
    public @Nullable EntityReference<LivingEntity> getOwnerReference() {
        return this.owner;
    }

    protected @Nullable LivingEntity getMaster() {
        LivingEntity master = this.getOwner();
        return master != null && master.isAlive() ? master : null;
    }

    protected abstract void spawnVanishEffects(@NotNull ServerLevel level);

    protected void vanish(@NotNull ServerLevel level) {
        this.spawnVanishEffects(level);
        this.discard();
    }

    @Override
    public void die(@NotNull DamageSource source) {
        if (this.lifetime != PERMANENT && this.level() instanceof ServerLevel serverLevel) {
            this.spawnVanishEffects(serverLevel);
        }
        super.die(source);
    }

    protected boolean isAlly(Entity other) {
        return this.wild ? this.isWildAlly(other) : this.isOwnedAlly(other);
    }

    /** Par défaut : le Huntsman et les mobs sauvages de la même classe. */
    protected boolean isWildAlly(Entity other) {
        return other instanceof Huntsman
                || (other.getClass() == this.getClass() && ((AbstractSummonedMonster) other).wild);
    }

    /** Le maître et tout ce qui lui appartient. */
    protected boolean isOwnedAlly(Entity other) {
        if (this.owner == null) return false;
        if (other.getUUID().equals(this.owner.getUUID())) return true;

        return other instanceof OwnableEntity pet
                && pet.getOwnerReference() != null
                && pet.getOwnerReference().getUUID().equals(this.owner.getUUID());
    }

    @Override
    public boolean canAttack(@NotNull LivingEntity target) {
        return !this.isAlly(target) && super.canAttack(target);
    }

    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker != null && this.isAlly(attacker)) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected void customServerAiStep(@NotNull ServerLevel level) {
        super.customServerAiStep(level);

        if (this.lifetime != PERMANENT && --this.lifetime <= 0) {
            this.vanish(level);
            return;
        }

        LivingEntity master = this.getMaster();
        if (master == null) return;

        LivingEntity prey = this.findPrey(master);
        if (prey != null && prey.isAlive() && this.canAttack(prey)) {
            this.setTarget(prey);
        } else if (master instanceof Mob) {
            this.setTarget(null);
        }
    }

    private @Nullable LivingEntity findPrey(LivingEntity master) {
        if (master instanceof Mob mob) return mob.getTarget();

        if (master.tickCount - master.getLastHurtMobTimestamp() < 200) {
            LivingEntity victim = master.getLastHurtMob();
            if (victim != null && victim.isAlive()) return victim;
        }
        return master.getLastHurtByMob();
    }

    @Override
    protected boolean shouldDropLoot(@NotNull ServerLevel level) {
        return this.wild && super.shouldDropLoot(level);
    }

    @Override
    public boolean shouldDropExperience() {
        return this.wild && super.shouldDropExperience();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return this.wild && this.getMaster() == null;
    }

    @Override
    protected void addAdditionalSaveData(@NotNull ValueOutput output) {
        super.addAdditionalSaveData(output);
        EntityReference.store(this.owner, output, "Owner");
        output.putBoolean("Wild", this.wild);
        output.putInt("Lifetime", this.lifetime);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull ValueInput input) {
        super.readAdditionalSaveData(input);
        this.owner = EntityReference.read(input, "Owner");
        this.wild = input.getBooleanOr("Wild", true);
        this.lifetime = input.getIntOr("Lifetime", PERMANENT);
    }

    protected class FollowMasterGoal extends Goal {
        public FollowMasterGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity master = getMaster();
            return master != null && getTarget() == null && distanceToSqr(master) > 36.0D;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity master = getMaster();
            return master != null && getTarget() == null && distanceToSqr(master) > 9.0D;
        }

        @Override
        public void tick() {
            LivingEntity master = getMaster();
            if (master == null) return;

            if (!wild && distanceToSqr(master) > 576.0D && master.onGround()) {
                teleportTo(master.getX(), master.getY(), master.getZ());
            } else if (getNavigation().isDone() || tickCount % 10 == 0) {
                getNavigation().moveTo(master, 1.0D);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}