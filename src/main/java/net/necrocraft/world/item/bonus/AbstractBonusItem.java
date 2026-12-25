package net.necrocraft.world.item.bonus;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;
import net.necrocraft.world.entity.minion.MinionProfession;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.function.Supplier;

public abstract class AbstractBonusItem extends Item {
    protected AbstractBonusItem(Properties properties){
        super(properties);
    }

    public static boolean conditionPassif(Supplier<Boolean> condition){
        return condition.get();
    }

    public abstract @NotNull BonusType getBonusTypes();

    public @NotNull BonusTrigger getBonusTrigger(){
        return BonusTrigger.NONE;
    }

    public @NotNull MinionProfession getProfession() {
        return MinionProfession.NONE;
    }

    public Set<MinionPermission> getPermissions() {
        return Set.of();
    }

    /**
     * Trigger firing {@link #applySyncedEffect(AbstractMinion)}.
     * Same as {@link #getBonusTrigger()} unless overridden.
     */
    public @NotNull BonusTrigger getSyncedBonusTrigger(){
        return getBonusTrigger();
    }

    /** Effect applied to every minion carrying this bonus when {@link #getBonusTrigger()} fires. */
    public abstract void applyEffectes(@NotNull AbstractMinion minion);

    /**
     * Additional effect applied on top of {@link #applyEffectes(AbstractMinion)},
     * but only for minion implementations that explicitly opt in (see
     * {@link AbstractMinion#getSyncedBonusItem()}). No-op by default: most
     * bonuses don't need a minion-specific variant.
     */
    public void applySyncedEffect(@NotNull AbstractMinion minion) {}

    /**
     * Called server-side when a minion carrying this bonus is destroyed
     * (killed or discarded). No-op by default.
     */
    public void onMinionRemoved(@NotNull AbstractMinion minion) {}

    public @NotNull Set<EntityType<?>> getHuntableTargets() {
        return Set.of();
    }

    public boolean isSedentary() {
        return false;
    }
}