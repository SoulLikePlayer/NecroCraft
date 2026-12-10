package net.necrocraft.world.item.bonus.impl.farmer;

import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionProfession;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusTrigger;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

/**
 * Farmer bonus: a minion with no seed left in its inventory goes looking for some
 * in nearby chests. The behavior itself lives in
 * {@code FetchSeedsFromChestBehavior}; this item only declares the capability
 * (see {@link AbstractMinion#canScavengeSeeds()}), like {@code AUTO_PLANT} / {@code AUTO_TILL}.
 */
public class SeedScavengerBonusItem extends AbstractBonusItem {

    public SeedScavengerBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.PASSIVE;
    }

    @Override
    public @NotNull BonusTrigger getBonusTrigger() {
        return BonusTrigger.SEED_SCAVENGING;
    }

    @Override
    public @NotNull MinionProfession getProfession() {
        return MinionProfession.FARMER;
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {}
}