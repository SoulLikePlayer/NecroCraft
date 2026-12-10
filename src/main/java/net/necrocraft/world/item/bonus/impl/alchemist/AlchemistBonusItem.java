package net.necrocraft.world.item.bonus.impl.alchemist;

import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionProfession;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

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
}
