package net.necrocraft.world.entity.ai.brain.behavior;

import com.mojang.logging.LogUtils;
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
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * "Fetch something from a nearby chest/barrel", for any number of {@link FetchSpec}s in one behavior.
 * <p>
 * Each trip serves <b>one</b> spec (the first one that is allowed, missing its item and has work to do),
 * so the per-item chest memory stays exact:
 * <ul>
 *     <li>chests known to hold the item are visited first (nearest first);</li>
 *     <li>then chests never looked into (or whose "empty" mark expired);</li>
 *     <li>chests marked empty / unreachable are skipped for 5 minutes.</li>
 * </ul>
 * Replaces {@code AbstractFetchFromChestBehavior} and its per-item subclasses.
 */
public class FetchFromChestBehavior extends Behavior<@NotNull AbstractMinion> {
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
    private final List<FetchSpec> specs;

    private long nextScanTick;

    /** The spec of the trip in progress. */
    private @Nullable FetchSpec active;
    private @Nullable BlockPos target;
    private @Nullable Container openContainer;
    private long deadline;
    private long openedAt;
    private int repaths;
    private boolean finished;

    /**
     * @param horizontalRadius how far around itself the minion looks for chests
     * @param workRadius       the radius the job behaviors work in, given to {@link FetchSpec#hasWork()}
     */
    public FetchFromChestBehavior(double speedModifier, int horizontalRadius, int workRadius, List<FetchSpec> specs) {
        super(conditions(specs), 20, 400);
        this.speedModifier = speedModifier;
        this.horizontalRadius = horizontalRadius;
        this.workRadius = workRadius;
        this.specs = List.copyOf(specs);
    }

    private static Map<MemoryModuleType<?>, MemoryStatus> conditions(List<FetchSpec> specs) {
        Map<MemoryModuleType<?>, MemoryStatus> map = new HashMap<>();
        for (FetchSpec spec : specs) {
            map.put(spec.memory(), MemoryStatus.REGISTERED);
        }
        map.put(ModMemoryModules.WORKING.get(), MemoryStatus.VALUE_ABSENT);
        return map;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, AbstractMinion minion) {
        long now = level.getGameTime();
        boolean attempted = false;
        boolean anyWork = false;

        for (FetchSpec spec : specs) {
            if (!spec.allowed().test(minion) || spec.alreadyHas().test(minion)) {
                continue;
            }
            if (now < nextScanTick) {
                return false;
            }
            attempted = true;
            if (!spec.hasWork().test(level, minion, workRadius)) {
                continue;
            }
            anyWork = true;
            BlockPos found = findTarget(level, minion, spec, now);
            if (found != null) {
                active = spec;
                target = found;
                nextScanTick = now + SCAN_INTERVAL;
                return true;
            }
        }

        if (attempted) {
            nextScanTick = now + (anyWork ? SCAN_INTERVAL : NO_WORK_INTERVAL);
        }
        return false;
    }

    @Override
    protected void start(ServerLevel level, AbstractMinion minion, long gameTime) {
        minion.getBrain().setMemory(ModMemoryModules.WORKING.get(), Unit.INSTANCE);
        deadline = gameTime + WALK_TIMEOUT;
        repaths = 0;
        finished = false;
        openContainer = null;
        moveToTarget(minion, gameTime);
    }

    @Override
    protected boolean canStillUse(ServerLevel level, AbstractMinion minion, long gameTime) {
        return !finished && target != null && active != null && active.allowed().test(minion);
    }

    @Override
    protected void tick(ServerLevel level, AbstractMinion minion, long gameTime) {
        FetchSpec spec = active;
        if (target == null || spec == null || finished) {
            return;
        }

        if (openContainer != null) {
            if (gameTime - openedAt >= OPEN_TICKS) {
                takeItems(minion, spec, gameTime);
                finished = true;
            }
            return;
        }

        if (spec.alreadyHas().test(minion)) {
            finished = true;
            return;
        }
        if (gameTime > deadline) {
            giveUp(minion, spec, gameTime);
            return;
        }

        if (minion.distanceToSqr(Vec3.atCenterOf(target)) <= REACH_SQR) {
            minion.getNavigation().stop();
            open(level, minion, spec, gameTime);
        } else if (minion.getNavigation().isDone()) {
            if (++repaths > MAX_REPATHS) {
                giveUp(minion, spec, gameTime);
            } else {
                moveToTarget(minion, gameTime);
            }
        }
    }

    @Override
    protected void stop(ServerLevel level, AbstractMinion minion, long gameTime) {
        closeContainer(minion);
        minion.getNavigation().stop();
        minion.getBrain().eraseMemory(ModMemoryModules.WORKING.get());
        target = null;
        active = null;
        finished = false;
    }

    private void moveToTarget(AbstractMinion minion, long gameTime) {
        if (target == null || active == null) {
            return;
        }
        PathNavigation navigation = minion.getNavigation();
        Path path = navigation.createPath(target, 1);
        if (path == null) {
            giveUp(minion, active, gameTime);
            return;
        }
        navigation.moveTo(path, speedModifier);
    }

    /** Unreachable or stuck: treat the chest like an empty one so it is skipped for 5 minutes. */
    private void giveUp(AbstractMinion minion, FetchSpec spec, long gameTime) {
        if (target != null) {
            memoryOf(minion, spec.memory()).markEmpty(target, gameTime);
        }
        finished = true;
    }

    private void open(ServerLevel level, AbstractMinion minion, FetchSpec spec, long gameTime) {
        Container container = target == null ? null : containerAt(level, target);
        if (container == null) {
            if (target != null) {
                memoryOf(minion, spec.memory()).forget(target);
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

    private void takeItems(AbstractMinion minion, FetchSpec spec, long now) {
        Container chest = openContainer;
        if (chest == null || target == null) {
            return;
        }
        SeedChestMemory memory = memoryOf(minion, spec.memory());

        Map<Item, Integer> taken = new HashMap<>();
        int movedTotal = 0;
        boolean inventoryFull = false;

        for (int slot = 0; slot < chest.getContainerSize() && !inventoryFull; slot++) {
            ItemStack stack = chest.getItem(slot);
            if (stack.isEmpty() || !spec.wanted().test(minion, stack)) {
                continue;
            }
            Item item = stack.getItem();
            int wanted = Math.min(stack.getCount(), spec.maxPerType() - taken.getOrDefault(item, 0));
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

        if (containsWanted(chest, minion, spec)) {
            memory.markWithSeeds(target, now);
            if (movedTotal == 0) {
                nextScanTick = now + FULL_INVENTORY_COOLDOWN;
            }
        } else {
            memory.markEmpty(target, now);
        }

        closeContainer(minion);
    }

    private static boolean containsWanted(Container chest, AbstractMinion minion, FetchSpec spec) {
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (!stack.isEmpty() && spec.wanted().test(minion, stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Known chests with the item first, then never-seen / expired ones; known-empty ones are skipped.
     * Also refreshes the spec's memory (drops expired marks and chests that no longer exist).
     */
    private @Nullable BlockPos findTarget(ServerLevel level, AbstractMinion minion, FetchSpec spec, long now) {
        SeedChestMemory memory = memoryOf(minion, spec.memory());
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

    public static SeedChestMemory memoryOf(AbstractMinion minion, MemoryModuleType<SeedChestMemory> type) {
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
    public static BlockPos canonical(BlockState state, BlockPos pos) {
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