package net.necrocraft.world.item.bonus.impl.farmer;

import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusTrigger;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Set;

public class BonePalmBonusItem extends AbstractBonusItem {
    public BonePalmBonusItem(Properties p) {
        super(p);
    }

    @Override
    public @NotNull BonusType getBonusTypes() { return BonusType.PASSIVE; }

    @Override
    public Set<MinionPermission> getPermissions() {
        return EnumSet.of(MinionPermission.AUTO_FERTILIZE);
    }

    @Override
    public boolean isSedentary() { return true; }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {}
}