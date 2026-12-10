package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractFetchFromChestBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;

/**
 * Bone Palm: a sedentary farmer minion carrying the Bone Palm bonus that has NO bone meal
 * in its inventory walks to a nearby chest/barrel and takes some, but only when there is
 * a crop around that bone meal could actually help to grow.
 * <p>
 * Chest knowledge is kept in its own memory ({@link ModMemoryModules#BONE_MEAL_CHESTS}),
 * independent from the seed one.
 */
public class FetchBoneMealFromChestBehavior extends AbstractFetchFromChestBehavior {
    private static final int MAX_BONE_MEAL = 32;

    public FetchBoneMealFromChestBehavior(double speedModifier, int horizontalRadius, int workRadius) {
        super(speedModifier, horizontalRadius, workRadius, ModMemoryModules.BONE_MEAL_CHESTS.get());
    }

    @Override
    protected boolean canFetch(AbstractMinion minion) {
        return minion.hasPermission(MinionPermission.AUTO_FERTILIZE) && minion.isSedentary();
    }

    @Override
    protected boolean alreadyHasItem(AbstractMinion minion) {
        return FertilizeCropsBehavior.hasBoneMeal(minion);
    }

    @Override
    protected boolean isWanted(ItemStack stack) {
        return stack.is(Items.BONE_MEAL);
    }

    @Override
    protected boolean hasWork(ServerLevel level, AbstractMinion minion, int workRadius) {
        return FertilizeCropsBehavior.hasFertilizableCrop(level, minion, workRadius);
    }

    @Override
    protected int maxPerItemType() {
        return MAX_BONE_MEAL;
    }
}