package net.necrocraft.world.item.bonus.impl.farmer;

import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;
import net.necrocraft.world.entity.minion.MinionProfession;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Set;

public class NetherWartFarmerBonusItem extends AbstractBonusItem {

    public NetherWartFarmerBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.PROFESSION;
    }

    @Override
    public boolean isSedentary() {
        return true;
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {
    }

    @Override
    public @NotNull MinionProfession getProfession() {
        return MinionProfession.FARMER;
    }

    @Override
    public Set<MinionPermission> getPermissions() {
        return EnumSet.of(MinionPermission.ONLY_RECOLT_NETHER_WART, MinionPermission.DONT_LOOK_AT_THE_PLAYER);
    }
}
