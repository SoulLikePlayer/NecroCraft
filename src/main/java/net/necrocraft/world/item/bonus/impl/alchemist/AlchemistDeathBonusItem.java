package net.necrocraft.world.item.bonus.impl.alchemist;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusTrigger;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

public class AlchemistDeathBonusItem extends AbstractBonusItem {
    private static final float CLOUD_RADIUS = 3.0F;
    private static final float RADIUS_ON_USE = -0.5F;
    private static final int CLOUD_DURATION = 600;
    private static final int CLOUD_WAIT_TIME = 10;

    private static final int SPLASH_LEVEL_EVENT = 2002;

    public AlchemistDeathBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.POST_MORTEM;
    }

    @Override
    public @NotNull BonusTrigger getBonusTrigger() {
        return BonusTrigger.ON_DEATH;
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {
        if (!(minion.level() instanceof ServerLevel level) || minion.getHealth() > 0.0F) {
            return;
        }

        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (!isPotion(stack)) {
                continue;
            }

            PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            if (!contents.hasEffects()) {
                continue;
            }

            spawnCloud(level, minion, contents);
            minion.removeItemNoUpdate(slot);
        }
    }

    private static boolean isPotion(@NotNull ItemStack stack) {
        return stack.is(Items.POTION)
                || stack.is(Items.SPLASH_POTION)
                || stack.is(Items.LINGERING_POTION);
    }

    private static void spawnCloud(@NotNull ServerLevel level,
                                   @NotNull AbstractMinion minion,
                                   @NotNull PotionContents contents) {
        AreaEffectCloud cloud = new AreaEffectCloud(level, minion.getX(), minion.getY(), minion.getZ());
        cloud.setOwner(minion.getOwner());
        cloud.setRadius(CLOUD_RADIUS);
        cloud.setRadiusOnUse(RADIUS_ON_USE);
        cloud.setDuration(CLOUD_DURATION);
        cloud.setWaitTime(CLOUD_WAIT_TIME);
        cloud.setRadiusPerTick(-CLOUD_RADIUS / CLOUD_DURATION);

        ItemStack lingering = new ItemStack(Items.LINGERING_POTION);
        lingering.set(DataComponents.POTION_CONTENTS, contents);
        cloud.applyComponentsFromItemStack(lingering);

        level.addFreshEntity(cloud);
        level.levelEvent(SPLASH_LEVEL_EVENT, minion.blockPosition(), contents.getColor());
    }
}