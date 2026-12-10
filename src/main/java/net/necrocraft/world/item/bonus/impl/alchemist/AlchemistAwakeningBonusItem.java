package net.necrocraft.world.item.bonus.impl.alchemist;

import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionProfession;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusTrigger;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

public class AlchemistAwakeningBonusItem extends AbstractBonusItem {
    public AlchemistAwakeningBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.PASSIVE;
    }

    @Override
    public @NotNull BonusTrigger getBonusTrigger() {
        return BonusTrigger.ADVANCED_JOB;
    }

    @Override
    public @NotNull MinionProfession getProfession() {
        return MinionProfession.ALCHEMIST;
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {

    }
}
