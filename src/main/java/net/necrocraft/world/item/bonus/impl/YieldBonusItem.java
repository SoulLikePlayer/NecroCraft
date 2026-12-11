package net.necrocraft.world.item.bonus.impl;

import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Set;

public class YieldBonusItem extends AbstractBonusItem {
    public YieldBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.PASSIVE;
    }

    @Override
    public Set<MinionPermission> getPermissions() {
        return EnumSet.of(MinionPermission.DOUBLE_DROPS);
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {

    }
}
