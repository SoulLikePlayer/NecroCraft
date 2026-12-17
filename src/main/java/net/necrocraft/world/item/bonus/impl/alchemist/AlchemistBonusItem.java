package net.necrocraft.world.item.bonus.impl.alchemist;

import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;
import net.necrocraft.world.entity.minion.MinionProfession;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Set;

public class AlchemistBonusItem extends AbstractBonusItem {
    public AlchemistBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.PROFESSION;
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {
    }

    @Override
    public @NotNull MinionProfession getProfession() {
        return MinionProfession.ALCHEMIST;
    }

    @Override
    public Set<MinionPermission> getPermissions() {
        return EnumSet.of(MinionPermission.CAN_BREW);
    }
}
