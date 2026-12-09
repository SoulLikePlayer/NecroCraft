package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.item.bonus.BonusUtil;
import net.necrocraft.world.item.bonus.impl.StorageBonusItem;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.Predicate;

/**
 * Brain port of the former {@code StoreItemsInContainerGoal}: a minion carrying a
 * {@link StorageBonusItem} walks to the nearest chest, barrel or ender chest and
 * deposits the items its jobs don't need, with open/close sound and visual state.
 * <p>
 * What may be deposited is decided by a {@link JobStoragePolicy} (one per job,
 * aggregated by {@link CompositeStoragePolicy}): e.g. a farmer keeps its hoe, its
 * bone meal and its seeds while there is something to plant. The filter is
 * evaluated once per decision (start, and again on arrival), never per item scan.
 * <p>
 * Marks itself with {@link ModMemoryModules#WORKING} while running so that other
 * work behaviors (farming...) don't fight over the navigation, and never runs
 * while the minion has an attack target.
 */
public class StoreItemsInContainerBehavior extends Behavior<AbstractMinion> {

    private static final int SEARCH_HORIZONTAL_RADIUS = 8;
    private static final int SEARCH_VERTICAL_RADIUS = 4;
    private static final int SEARCH_COOLDOWN = 100;
    private static final double REACH_DISTANCE_SQ = 3.0D * 3.0D;
    private static final int OPEN_ANIMATION_DELAY = 10;

    private static final int MAX_DURATION = 1200;

    /** Policy used when no job restricts what can be stored: everything goes. */
    private static final JobStoragePolicy DEPOSIT_ALL = new JobStoragePolicy() {
        @Override
        public Predicate<ItemStack> depositFilter(ServerLevel level, AbstractMinion minion) {
            return stack -> true;
        }
    };

    private final double speedModifier;
    private final JobStoragePolicy policy;

    private @Nullable BlockPos targetContainerPos;
    private Predicate<ItemStack> depositFilter = stack -> true;
    private int searchCooldown;
    private int openDelayTicks = -1;
    private boolean containerVisuallyOpened = false;

    public StoreItemsInContainerBehavior(double speedModifier) {
        this(speedModifier, DEPOSIT_ALL);
    }

    public StoreItemsInContainerBehavior(double speedModifier, JobStoragePolicy policy) {
        super(Map.of(
                ModMemoryModules.WORKING.get(), MemoryStatus.VALUE_ABSENT,
                MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_ABSENT), MAX_DURATION);
        this.speedModifier = speedModifier;
        this.policy = policy;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, AbstractMinion minion) {
        if (minion.isEmpty() || !hasStorageBonus(minion)) {
            return false;
        }
        if (--this.searchCooldown > 0) {
            return false;
        }
        this.searchCooldown = SEARCH_COOLDOWN;

        // One policy evaluation per cooldown cycle (it may scan the terrain).
        this.depositFilter = this.policy.depositFilter(level, minion);
        if (!hasDepositable(minion)) {
            return false;
        }

        this.targetContainerPos = findNearestContainer(minion);
        return this.targetContainerPos != null;
    }

    @Override
    protected boolean canStillUse(ServerLevel level, AbstractMinion minion, long gameTime) {
        return this.targetContainerPos != null
                && hasDepositable(minion)
                && !minion.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                && hasStorageBonus(minion)
                && isValidContainer(level, this.targetContainerPos);
    }

    @Override
    protected void start(ServerLevel level, AbstractMinion minion, long gameTime) {
        this.openDelayTicks = -1;
        this.containerVisuallyOpened = false;
        minion.getBrain().setMemory(ModMemoryModules.WORKING.get(), Unit.INSTANCE);
        moveTowardTarget(minion);
    }

    @Override
    protected void stop(ServerLevel level, AbstractMinion minion, long gameTime) {
        if (this.containerVisuallyOpened && this.targetContainerPos != null) {
            setContainerVisuallyOpen(level, this.targetContainerPos, false);
        }
        this.containerVisuallyOpened = false;
        this.targetContainerPos = null;
        this.openDelayTicks = -1;
        minion.clearOpenedChestPos();
        minion.getNavigation().stop();
        minion.getBrain().eraseMemory(ModMemoryModules.WORKING.get());
    }

    @Override
    protected void tick(ServerLevel level, AbstractMinion minion, long gameTime) {
        if (this.targetContainerPos == null) {
            return;
        }

        double distanceSq = minion.blockPosition().distSqr(this.targetContainerPos);
        if (distanceSq > REACH_DISTANCE_SQ) {
            if (minion.getNavigation().isDone()) {
                moveTowardTarget(minion);
            }
            return;
        }

        minion.getNavigation().stop();
        minion.getLookControl().setLookAt(
                this.targetContainerPos.getX() + 0.5D,
                this.targetContainerPos.getY() + 0.5D,
                this.targetContainerPos.getZ() + 0.5D);

        if (this.openDelayTicks < 0) {
            minion.setOpenedChestPos(this.targetContainerPos);
            setContainerVisuallyOpen(level, this.targetContainerPos, true);
            this.openDelayTicks = OPEN_ANIMATION_DELAY;
            return;
        }

        if (this.openDelayTicks > 0) {
            this.openDelayTicks--;
            return;
        }

        depositInventory(level, minion, this.targetContainerPos);
        setContainerVisuallyOpen(level, this.targetContainerPos, false);

        minion.clearOpenedChestPos();

        this.targetContainerPos = null;
        this.openDelayTicks = -1;
    }

    private void moveTowardTarget(AbstractMinion minion) {
        if (this.targetContainerPos == null) {
            return;
        }
        minion.getNavigation().moveTo(
                this.targetContainerPos.getX() + 0.5D,
                this.targetContainerPos.getY(),
                this.targetContainerPos.getZ() + 0.5D,
                this.speedModifier);
    }

    private @Nullable BlockPos findNearestContainer(AbstractMinion minion) {
        BlockPos origin = minion.blockPosition();
        Level level = minion.level();

        BlockPos best = null;
        long bestDistSq = Long.MAX_VALUE;

        for (int dx = -SEARCH_HORIZONTAL_RADIUS; dx <= SEARCH_HORIZONTAL_RADIUS; dx++) {
            for (int dz = -SEARCH_HORIZONTAL_RADIUS; dz <= SEARCH_HORIZONTAL_RADIUS; dz++) {
                for (int dy = -SEARCH_VERTICAL_RADIUS; dy <= SEARCH_VERTICAL_RADIUS; dy++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!isValidContainer(level, pos)) {
                        continue;
                    }
                    long distSq = (long) pos.distSqr(origin);
                    if (distSq < bestDistSq) {
                        bestDistSq = distSq;
                        best = pos.immutable();
                    }
                }
            }
        }
        return best;
    }

    private static boolean isValidContainer(Level level, BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        return block instanceof ChestBlock || block instanceof EnderChestBlock || block instanceof BarrelBlock;
    }

    private void setContainerVisuallyOpen(ServerLevel level, BlockPos pos, boolean open) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        if (block instanceof BarrelBlock) {
            level.setBlock(pos, state.setValue(BarrelBlock.OPEN, open), Block.UPDATE_CLIENTS);
            level.playSound(null, pos,
                    open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE,
                    SoundSource.BLOCKS, 0.5F, open ? 1.0F : 0.9F);
        } else if (block instanceof EnderChestBlock) {
            level.blockEvent(pos, block, 1, open ? 1 : 0);
            level.playSound(null, pos,
                    open ? SoundEvents.ENDER_CHEST_OPEN : SoundEvents.ENDER_CHEST_CLOSE,
                    SoundSource.BLOCKS, 0.5F, open ? 1.0F : 0.9F);
        } else if (block instanceof ChestBlock) {
            level.blockEvent(pos, block, 1, open ? 1 : 0);
            level.playSound(null, pos,
                    open ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE,
                    SoundSource.BLOCKS, 0.5F, open ? 1.0F : 0.9F);
        }

        this.containerVisuallyOpened = open;
    }

    /**
     * Whether at least one stack in the minion's inventory may be deposited
     * according to the filter computed by the policy.
     */
    private boolean hasDepositable(AbstractMinion minion) {
        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (!stack.isEmpty() && this.depositFilter.test(stack)) {
                return true;
            }
        }
        return false;
    }

    private void depositInventory(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof Container container)) {
            return;
        }

        // The situation may have changed while walking (new work appeared, seeds picked up...).
        this.depositFilter = this.policy.depositFilter(level, minion);
        long now = level.getGameTime();

        for (int slot = 0; slot < minion.getContainerSize(); slot++) {
            ItemStack stack = minion.getItem(slot);
            if (stack.isEmpty() || !this.depositFilter.test(stack)) {
                continue;
            }

            ItemStack before = stack.copy();
            ItemStack rest = insertIntoContainer(container, stack);
            minion.setItem(slot, rest);

            if (rest.getCount() < before.getCount()) {
                this.policy.onDeposited(minion, pos, before, now);
            }
        }
    }

    private static ItemStack insertIntoContainer(Container container, ItemStack stack) {
        for (int i = 0; i < container.getContainerSize() && !stack.isEmpty(); i++) {
            ItemStack slot = container.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)) {
                int space = slot.getMaxStackSize() - slot.getCount();
                if (space > 0) {
                    int moved = Math.min(space, stack.getCount());
                    slot.grow(moved);
                    stack.shrink(moved);
                    container.setChanged();
                }
            }
        }

        for (int i = 0; i < container.getContainerSize() && !stack.isEmpty(); i++) {
            if (container.getItem(i).isEmpty()) {
                int moved = Math.min(stack.getMaxStackSize(), stack.getCount());
                ItemStack toPlace = stack.copy();
                toPlace.setCount(moved);
                container.setItem(i, toPlace);
                stack.shrink(moved);
                container.setChanged();
            }
        }
        return stack;
    }

    private static boolean hasStorageBonus(AbstractMinion minion) {
        for (Identifier bonusId : minion.getBonuses()) {
            if (BonusUtil.resolve(bonusId).filter(StorageBonusItem.class::isInstance).isPresent()) {
                return true;
            }
        }
        return false;
    }
}