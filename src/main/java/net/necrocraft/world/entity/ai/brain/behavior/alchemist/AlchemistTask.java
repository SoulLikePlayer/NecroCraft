package net.necrocraft.world.entity.ai.brain.behavior.alchemist;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;
import org.jspecify.annotations.Nullable;

/**
 * The alchemist's jobs: one constant = a permission + "is this block a target?" + "do it".
 * {@link AlchemistWorkBehavior} runs them all with one scan.
 * <p>
 * <b>Declaration order is the priority.</b> The only access condition of a task is its
 * {@link MinionPermission}: neither the profession nor the advanced job is checked here.
 * <p>
 * A new task is one permission and one constant: no new behavior, no new brain wiring.
 */
public enum AlchemistTask {
    /** One step on a brewing stand, chosen by {@link BrewStep}. */
    BREW(MinionPermission.CAN_BREW, 2, 6.0D) {
        @Override
        boolean canTarget(Level l, AbstractMinion m, BlockPos p) {
            return l.getBlockState(p).is(Blocks.BREWING_STAND)
                    && l.getBlockEntity(p) instanceof BrewingStandBlockEntity stand
                    && BrewStep.next(l, m, stand) != null;
        }

        @Override
        void run(ServerLevel l, AbstractMinion m, BlockPos p) {
            BrewStep.perform(l, m, p);
        }
    },

    /**
     * Fills one glass bottle at a water source with air above it. The source is not consumed.
     * The minion carries at most one stand load ({@value BrewContext#BOTTLE_SLOTS} water bottles)
     * and needs a free inventory slot.
     */
    FILL_BOTTLE(MinionPermission.CAN_FILL_WATER_BOTTLES, 2, 9.0D) {
        @Override
        boolean canTarget(Level l, AbstractMinion m, BlockPos p) {
            if (!l.getBlockState(p).is(Blocks.WATER) || !l.getFluidState(p).isSource()
                    || !l.getBlockState(p.above()).isAir()) {
                return false;
            }
            int water = 0;
            boolean hasGlass = false;
            boolean hasRoom = false;
            for (int slot = 0; slot < m.getContainerSize(); slot++) {
                ItemStack stack = m.getItem(slot);
                if (stack.isEmpty()) {
                    hasRoom = true;
                } else if (stack.is(Items.GLASS_BOTTLE)) {
                    hasGlass = true;
                } else if (BrewRules.isWaterBottle(stack)) {
                    water++;
                }
            }
            return hasGlass && hasRoom && water < BrewContext.BOTTLE_SLOTS;
        }

        @Override
        void run(ServerLevel l, AbstractMinion m, BlockPos p) {
            if (!m.consumeItem(Items.GLASS_BOTTLE, 1)) {
                return;
            }
            m.storeItemStack(PotionContents.createItemStack(Items.POTION, Potions.WATER));
            l.playSound(null, p, SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
            m.swing(InteractionHand.MAIN_HAND);
        }
    };

    private static final AlchemistTask[] ORDER = values();

    public static final int MAX_VERTICAL_RADIUS = computeMaxVerticalRadius();

    private final MinionPermission permission;
    private final int verticalRadius;
    private final double interactRangeSq;

    /**
     * @param permission      sole access condition of the task
     * @param verticalRadius  maximum height difference between minion and target, in blocks
     * @param interactRangeSq squared interaction range
     */
    AlchemistTask(MinionPermission permission, int verticalRadius, double interactRangeSq) {
        this.permission = permission;
        this.verticalRadius = verticalRadius;
        this.interactRangeSq = interactRangeSq;
    }

    /** Is there work at {@code pos} right now? Must not modify anything. */
    abstract boolean canTarget(Level level, AbstractMinion minion, BlockPos pos);

    /** Does one action, once the minion is in range. */
    abstract void run(ServerLevel level, AbstractMinion minion, BlockPos pos);

    public double interactRangeSq() {
        return interactRangeSq;
    }

    private static int computeMaxVerticalRadius() {
        int max = 0;
        for (AlchemistTask task : values()) {
            max = Math.max(max, task.verticalRadius);
        }
        return max;
    }

    /** Does the minion have the permission for at least one task? */
    public static boolean anyAllowed(AbstractMinion minion) {
        for (AlchemistTask task : ORDER) {
            if (minion.hasPermission(task.permission)) {
                return true;
            }
        }
        return false;
    }

    /** The highest priority task applicable at {@code pos}, or {@code null}. */
    public static @Nullable AlchemistTask at(Level level, AbstractMinion minion, BlockPos pos) {
        int dy = Math.abs(pos.getY() - minion.getBlockY());
        for (AlchemistTask task : ORDER) {
            if (dy <= task.verticalRadius && minion.hasPermission(task.permission) && task.canTarget(level, minion, pos)) {
                return task;
            }
        }
        return null;
    }
}