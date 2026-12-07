package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.necrocraft.world.entity.ai.goal.farmer.FarmingUtil;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Brain port of {@code TillFarmlandGoal}: a minion with the auto-till bonus and a
 * hoe tills tillable soil near water, then plants a seed on it if it has one.
 * (The {@code canAutoTill()} gate used to live in a {@code GatedGoal} wrapper.
 * Like the goal, this does NOT require the minion to be sedentary.)
 */
public class TillFarmlandBehavior extends AbstractWorkBehavior {
    private static final int VERTICAL_RADIUS = 1;
    private static final int MAX_WATER_DISTANCE = 4;

    public TillFarmlandBehavior(double speedModifier, int horizontalRadius) {
        super(speedModifier, horizontalRadius, VERTICAL_RADIUS);
    }

    @Override
    protected boolean canWork(AbstractMinion minion) {
        return minion.canAutoTill() && hasHoe(minion);
    }

    @Override
    protected boolean isValidTarget(Level level, BlockPos pos) {
        if (!FarmingUtil.isTillableSoil(level.getBlockState(pos))) {
            return false;
        }
        if (!level.getBlockState(pos.above()).isAir()) {
            return false;
        }
        return isNearWater(level, pos);
    }

    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!isValidTarget(level, pos) || !damageHoe(level, minion)) {
            return;
        }

        level.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState());
        level.playSound(null, pos, SoundEvents.HOE_TILL, SoundSource.NEUTRAL, 1.0F, 1.0F);

        for (Map.Entry<Block, Item> entry : FarmingUtil.cropToSeedMap().entrySet()) {
            if (minion.consumeItem(entry.getValue(), 1)) {
                level.setBlockAndUpdate(pos.above(), entry.getKey().defaultBlockState());
                break;
            }
        }
    }

    private static boolean hasHoe(AbstractMinion minion) {
        return findHoeHandSlot(minion) != null || findHoeInventorySlot(minion) >= 0;
    }

    private static boolean damageHoe(ServerLevel level, AbstractMinion minion) {
        EquipmentSlot handSlot = findHoeHandSlot(minion);
        if (handSlot != null) {
            ItemStack hoeStack = minion.getItemBySlot(handSlot);
            hoeStack.hurtAndBreak(1, level, null, item -> {});
            minion.setItemSlot(handSlot, hoeStack.isEmpty() ? ItemStack.EMPTY : hoeStack);
            return true;
        }

        int invSlot = findHoeInventorySlot(minion);
        if (invSlot >= 0) {
            ItemStack hoeStack = minion.getItem(invSlot);
            hoeStack.hurtAndBreak(1, level, null, item -> {});
            minion.setItem(invSlot, hoeStack.isEmpty() ? ItemStack.EMPTY : hoeStack);
            return true;
        }
        return false;
    }

    private static @Nullable EquipmentSlot findHoeHandSlot(AbstractMinion minion) {
        if (FarmingUtil.isHoe(minion.getItemBySlot(EquipmentSlot.MAINHAND))) {
            return EquipmentSlot.MAINHAND;
        }
        if (FarmingUtil.isHoe(minion.getItemBySlot(EquipmentSlot.OFFHAND))) {
            return EquipmentSlot.OFFHAND;
        }
        return null;
    }

    private static int findHoeInventorySlot(AbstractMinion minion) {
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (!stack.isEmpty() && FarmingUtil.isHoe(stack)) {
                return slot;
            }
        }
        return -1;
    }

    private static boolean isNearWater(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -MAX_WATER_DISTANCE; dx <= MAX_WATER_DISTANCE; dx++) {
            for (int dz = -MAX_WATER_DISTANCE; dz <= MAX_WATER_DISTANCE; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    cursor.setWithOffset(pos, dx, dy, dz);
                    if (level.getFluidState(cursor).is(Fluids.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}