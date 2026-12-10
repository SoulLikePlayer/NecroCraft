package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractWorkBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;

/**
 * Bone Palm: a sedentary farmer minion carrying the Bone Palm bonus walks to the nearest
 * growing crop and uses one carried bone meal on it, exactly like a player would.
 * <p>
 * Bone meal is brought by {@link FetchBoneMealFromChestBehavior}. Planting runs before this
 * behavior in {@code MinionAi}, so freshly planted crops get fertilized right after.
 */
public class FertilizeCropsBehavior extends AbstractWorkBehavior {
    private static final int VERTICAL_RADIUS = 2;
    /** Vanilla "bone meal used" particles (green sparkles). */
    private static final int BONE_MEAL_PARTICLES_EVENT = 1505;

    public FertilizeCropsBehavior(double speedModifier, int horizontalRadius) {
        super(speedModifier, horizontalRadius, VERTICAL_RADIUS);
    }

    @Override
    protected boolean canWork(AbstractMinion minion) {
        return minion.isSedentary() && minion.hasPermission(MinionPermission.AUTO_FERTILIZE) && hasBoneMeal(minion);
    }

    @Override
    protected boolean isValidTarget(Level level, BlockPos pos) {
        return canFertilize(level, pos);
    }

    public static boolean canFertilize(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock) && !(state.getBlock() instanceof StemBlock)) {
            return false;
        }
        return state.getBlock() instanceof BonemealableBlock growable
                && growable.isValidBonemealTarget(level, pos, state);
    }

    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!canFertilize(level, pos) || !hasBoneMeal(minion)) {
            return;
        }

        if (BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, null)) {
            minion.consumeItem(Items.BONE_MEAL, 1);
            level.levelEvent(BONE_MEAL_PARTICLES_EVENT, pos, 15);
        }
    }

    public static boolean hasBoneMeal(AbstractMinion minion) {
        return minion.hasItem(Items.BONE_MEAL);
    }

    public static boolean hasFertilizableCrop(ServerLevel level, AbstractMinion minion, int horizontalRadius) {
        BlockPos center = minion.blockPosition();
        for (BlockPos cursor : BlockPos.betweenClosed(
                center.offset(-horizontalRadius, -VERTICAL_RADIUS, -horizontalRadius),
                center.offset(horizontalRadius, VERTICAL_RADIUS, horizontalRadius))) {
            if (canFertilize(level, cursor)) {
                return true;
            }
        }
        return false;
    }
}