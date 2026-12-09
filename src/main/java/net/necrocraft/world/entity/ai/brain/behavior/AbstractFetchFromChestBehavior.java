package net.necrocraft.world.entity.ai.brain.behavior;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.world.entity.ai.brain.ModMemoryModules;
import net.necrocraft.world.entity.ai.brain.SeedChestMemory;
import net.necrocraft.world.entity.minion.AbstractMinion;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Generic "fetch something from a nearby chest/barrel" behavior.
 * <p>
 * The minion walks to a chest/barrel, opens it, takes the wanted items and remembers
 * what it saw in a {@link SeedChestMemory} (one memory module per kind of item, so a
 * chest empty of seeds is not wrongly considered empty of bone meal):
 * <ul>
 *     <li>chests known to hold the item are visited first (nearest first);</li>
 *     <li>then chests it has never looked into (or whose "empty" mark expired);</li>
 *     <li>chests marked empty / unreachable are skipped for 5 minutes.</li>
 * </ul>
 * Subclasses only describe <i>what</i> is fetched and <i>when</i>.
 */
public abstract class AbstractFetchFromChestBehavior extends Behavior<@NotNull AbstractMinion> {
    private static final int VERTICAL_RADIUS = 3;

    private static final double REACH_SQR = 2.5D * 2.5D;
    private static final int OPEN_TICKS = 10;
    private static final int WALK_TIMEOUT = 360;
    private static final int MAX_REPATHS = 3;

    private static final int SCAN_INTERVAL = 100;

    private static final int NO_WORK_INTERVAL = 200;

    private static final int FULL_INVENTORY_COOLDOWN = 600;

    private final double speedModifier;
    private final int horizontalRadius;
    private final int workRadius;
    private final MemoryModuleType<SeedChestMemory> memoryType;

    private long nextScanTick;

    private @Nullable BlockPos target;
    private @Nullable Container openContainer;
    private long deadline;
    private long openedAt;
    private int repaths;
    private boolean finished;

    /**
     * @param horizontalRadius how far around itself the minion looks for chests
     * @param workRadius       the radius the job behaviors work in, given to {@link #hasWork}
     * @param memoryType       the memory module storing what the minion knows about chests for this item
     */
    protected AbstractFetchFromChestBehavior(double speedModifier, int horizontalRadius, int workRadius,
                                             MemoryModuleType<SeedChestMemory> memoryType) {
        super(conditions(memoryType), 20, 400);
        this.speedModifier = speedModifier;
        this.horizontalRadius = horizontalRadius;
        this.workRadius = workRadius;
        this.memoryType = memoryType;
    }

    private static Map<MemoryModuleType<?>, MemoryStatus> conditions(MemoryModuleType<SeedChestMemory> memoryType) {
        return Map.<MemoryModuleType<?>, MemoryStatus>of(
                memoryType, MemoryStatus.REGISTERED,
                ModMemoryModules.WORKING.get(), MemoryStatus.VALUE_ABSENT);
    }

    /** Does this minion have the right bonus / job / state to fetch this item at all? */
    protected abstract boolean canFetch(AbstractMinion minion);

    /** Does the minion already carry what it would come for? (then it does not go) */
    protected abstract boolean alreadyHasItem(AbstractMinion minion);

    /** Is this stack something to take from the chest? */
    protected abstract boolean isWanted(ItemStack stack);

    /** Is there anything around to use the item on? Avoids useless trips. */
    protected abstract boolean hasWork(ServerLevel level, AbstractMinion minion, int workRadius);

    /** Max number of each wanted item type taken per visit. */
    protected abstract int maxPerItemType();


    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, AbstractMinion minion) {
        if (!canFetch(minion) || alreadyHasItem(minion)) {
            return false;
        }
        long now = level.getGameTime();
        if (now < nextScanTick) {
            return false;
        }
        if (!hasWork(level, minion, workRadius)) {
            nextScanTick = now + NO_WORK_INTERVAL;
            return false;
        }
        nextScanTick = now + SCAN_INTERVAL;
        target = findTarget(level, minion, now);
        return target != null;
    }

    @Override
    protected void start(ServerLevel level, AbstractMinion minion, long gameTime) {
        minion.getBrain().setMemory(ModMemoryModules.WORKING.get(), Unit.INSTANCE);
        deadline = gameTime + WALK_TIMEOUT;
        repaths = 0;
        finished = false;
        openContainer = null;
        moveToTarget(level, minion, gameTime);
    }

    @Override
    protected boolean canStillUse(ServerLevel level, AbstractMinion minion, long gameTime) {
        return !finished && target != null && canFetch(minion);
    }

    @Override
    protected void tick(ServerLevel level, AbstractMinion minion, long gameTime) {
        if (target == null || finished) {
            return;
        }

        if (openContainer != null) {
            if (gameTime - openedAt >= OPEN_TICKS) {
                takeItems(minion, gameTime);
                finished = true;
            }
            return;
        }

        if (alreadyHasItem(minion)) {
            finished = true;
            return;
        }
        if (gameTime > deadline) {
            giveUp(minion, gameTime);
            return;
        }

        if (minion.distanceToSqr(Vec3.atCenterOf(target)) <= REACH_SQR) {
            minion.getNavigation().stop();
            open(level, minion, gameTime);
        } else if (minion.getNavigation().isDone()) {
            if (++repaths > MAX_REPATHS) {
                giveUp(minion, gameTime);
            } else {
                moveToTarget(level, minion, gameTime);
            }
        }
    }

    @Override
    protected void stop(ServerLevel level, AbstractMinion minion, long gameTime) {
        closeContainer(minion);
        minion.getNavigation().stop();
        minion.getBrain().eraseMemory(ModMemoryModules.WORKING.get());
        target = null;
        finished = false;
    }

    private void moveToTarget(ServerLevel level, AbstractMinion minion, long gameTime) {
        if (target == null) {
            return;
        }
        PathNavigation navigation = minion.getNavigation();
        Path path = navigation.createPath(target, 1);
        if (path == null) {
            giveUp(minion, gameTime);
            return;
        }
        navigation.moveTo(path, speedModifier);
    }

    /** Unreachable or stuck: treat the chest like an empty one so it is skipped for 5 minutes. */
    private void giveUp(AbstractMinion minion, long gameTime) {
        if (target != null) {
            memoryOf(minion).markEmpty(target, gameTime);
        }
        finished = true;
    }

    private void open(ServerLevel level, AbstractMinion minion, long gameTime) {
        Container container = target == null ? null : containerAt(level, target);
        if (container == null) {
            if (target != null) {
                memoryOf(minion).forget(target);
            }
            finished = true;
            return;
        }
        minion.setOpenedChestPos(target);
        container.startOpen(minion);
        openContainer = container;
        openedAt = gameTime;
    }

    private void closeContainer(AbstractMinion minion) {
        if (openContainer != null) {
            openContainer.stopOpen(minion);
            openContainer = null;
        }
        minion.clearOpenedChestPos();
    }

    private void takeItems(AbstractMinion minion, long now) {
        Container chest = openContainer;
        if (chest == null || target == null) {
            return;
        }
        SeedChestMemory memory = memoryOf(minion);

        Map<Item, Integer> taken = new HashMap<>();
        int movedTotal = 0;
        boolean inventoryFull = false;

        for (int slot = 0; slot < chest.getContainerSize() && !inventoryFull; slot++) {
            ItemStack stack = chest.getItem(slot);
            if (stack.isEmpty() || !isWanted(stack)) {
                continue;
            }
            Item item = stack.getItem();
            int wanted = Math.min(stack.getCount(), maxPerItemType() - taken.getOrDefault(item, 0));
            if (wanted <= 0) {
                continue;
            }
            ItemStack leftover = minion.storeItemStack(stack.copyWithCount(wanted));
            int moved = wanted - leftover.getCount();
            if (moved > 0) {
                stack.shrink(moved);
                chest.setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
                taken.merge(item, moved, Integer::sum);
                movedTotal += moved;
            }
            if (!leftover.isEmpty()) {
                inventoryFull = true;
            }
        }
        chest.setChanged();

        if (containsWanted(chest)) {
            memory.markWithSeeds(target, now);
            if (movedTotal == 0) {
                nextScanTick = now + FULL_INVENTORY_COOLDOWN;
            }
        } else {
            memory.markEmpty(target, now);
        }
        closeContainer(minion);
    }

    private boolean containsWanted(Container chest) {
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (!stack.isEmpty() && isWanted(stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Known chests with the item first, then never-seen / expired ones; known-empty ones are skipped.
     * Also refreshes the memory (drops expired marks and chests that no longer exist).
     */
    private @Nullable BlockPos findTarget(ServerLevel level, AbstractMinion minion, long now) {
        SeedChestMemory memory = memoryOf(minion);
        BlockPos center = minion.blockPosition();

        Set<BlockPos> found = new HashSet<>();
        BlockPos bestKnown = null;
        double bestKnownDist = Double.MAX_VALUE;
        BlockPos bestUnknown = null;
        double bestUnknownDist = Double.MAX_VALUE;

        for (BlockPos cursor : BlockPos.betweenClosed(
                center.offset(-horizontalRadius, -VERTICAL_RADIUS, -horizontalRadius),
                center.offset(horizontalRadius, VERTICAL_RADIUS, horizontalRadius))) {
            BlockState state = level.getBlockState(cursor);
            if (!isStorage(state)) {
                continue;
            }
            BlockPos pos = canonical(state, cursor);
            if (!found.add(pos)) {
                continue;
            }
            double dist = pos.distSqr(center);
            if (memory.isKnownWithSeeds(pos)) {
                if (dist < bestKnownDist) {
                    bestKnown = pos;
                    bestKnownDist = dist;
                }
            } else if (!memory.isKnownEmpty(pos, now) && dist < bestUnknownDist) {
                bestUnknown = pos;
                bestUnknownDist = dist;
            }
        }

        memory.prune(now, center, horizontalRadius, VERTICAL_RADIUS, found);
        return bestKnown != null ? bestKnown : bestUnknown;
    }

    private SeedChestMemory memoryOf(AbstractMinion minion) {
        return memoryOf(minion, memoryType);
    }

    protected static SeedChestMemory memoryOf(AbstractMinion minion, MemoryModuleType<SeedChestMemory> type) {
        Brain<AbstractMinion> brain = minion.getBrain();
        return brain.getMemory(type).orElseGet(() -> {
            SeedChestMemory memory = new SeedChestMemory();
            brain.setMemory(type, memory);
            return memory;
        });
    }

    protected static boolean isStorage(BlockState state) {
        return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock;
    }

    /** One key per container: a double chest is identified by its lowest half. */
    static BlockPos canonical(BlockState state, BlockPos pos) {
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos other = ChestBlock.getConnectedBlockPos(pos, state);
            return other.asLong() < pos.asLong() ? other.immutable() : pos.immutable();
        }
        return pos.immutable();
    }

    public static BlockPos canonical(Level level, BlockPos pos) {
        return canonical(level.getBlockState(pos), pos);
    }

    private static @Nullable Container containerAt(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock chest) {
            return ChestBlock.getContainer(chest, state, level, pos, false);
        }
        if (state.getBlock() instanceof BarrelBlock && level.getBlockEntity(pos) instanceof Container container) {
            return container;
        }
        return null;
    }
}