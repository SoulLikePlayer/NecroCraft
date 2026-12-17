package net.necrocraft.world.item.bonus.impl.alchemist;

import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;
import net.necrocraft.world.entity.minion.MinionProfession;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Set;

public class AlchemistAdvancedBonusItem extends AbstractBonusItem {
    public AlchemistAdvancedBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.PASSIVE;
    }

    @Override
    public Set<MinionPermission> getPermissions() {
        return EnumSet.of(MinionPermission.USE_ADVANCED_METHOD_FOR_PROFESSION,
                MinionPermission.CAN_BREWING_SUPERIOR_POTION,
                MinionPermission.CAN_BREWING_LINGERING_POTION,
                MinionPermission.CAN_BREWING_SPLASH_POTION,
                MinionPermission.CAN_BREWING_INVERTED_POTION);
    }

    @Override
    public @NotNull MinionProfession getProfession() {
        return MinionProfession.ALCHEMIST;
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {}
}
