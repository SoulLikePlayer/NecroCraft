package net.necrocraft.world.entity.ai.brain;

import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * What a minion knows about the containers around it, as far as seeds are concerned.
 * Stored in the brain under {@link ModMemoryModules#SEED_CHESTS} (never persisted:
 * the minion simply re-explores after a reload).
 * <ul>
 *     <li><b>with seeds</b>: seen holding seeds; stays remembered until visited again.</li>
 *     <li><b>empty</b>: seen without seeds (or unreachable); forgotten after
 *     {@link #EMPTY_EXPIRY_TICKS} because the player may have put seeds in since.</li>
 * </ul>
 * Keys are canonical positions (see the behavior): both halves of a double chest share one.
 */
public final class SeedChestMemory {
    public static final long EMPTY_EXPIRY_TICKS = 5L * 60L * 20L;

    private record Entry(boolean hasSeeds, long tick) {}

    private final Map<BlockPos, Entry> entries = new HashMap<>();

    public void markWithSeeds(BlockPos pos, long now) {
        entries.put(pos.immutable(), new Entry(true, now));
    }

    public void markEmpty(BlockPos pos, long now) {
        entries.put(pos.immutable(), new Entry(false, now));
    }

    public boolean isKnownWithSeeds(BlockPos pos) {
        Entry entry = entries.get(pos);
        return entry != null && entry.hasSeeds();
    }

    /** @return {@code true} if the chest was marked empty less than 5 minutes ago. */
    public boolean isKnownEmpty(BlockPos pos, long now) {
        Entry entry = entries.get(pos);
        return entry != null && !entry.hasSeeds() && now - entry.tick() < EMPTY_EXPIRY_TICKS;
    }

    public void forget(BlockPos pos) {
        entries.remove(pos);
    }

    /**
     * Drops expired "empty" entries, and any entry inside the scanned box that was not
     * found again (chest broken or replaced).
     */
    public void prune(long now, BlockPos center, int horizontal, int vertical, Set<BlockPos> stillThere) {
        Iterator<Map.Entry<BlockPos, Entry>> it = entries.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Entry> e = it.next();
            BlockPos pos = e.getKey();
            Entry entry = e.getValue();
            if (!entry.hasSeeds() && now - entry.tick() >= EMPTY_EXPIRY_TICKS) {
                it.remove();
                continue;
            }
            boolean inside = Math.abs(pos.getX() - center.getX()) <= horizontal
                    && Math.abs(pos.getZ() - center.getZ()) <= horizontal
                    && Math.abs(pos.getY() - center.getY()) <= vertical;
            if (inside && !stillThere.contains(pos)) {
                it.remove();
            }
        }
    }
}