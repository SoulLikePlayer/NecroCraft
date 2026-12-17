package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;
import org.jspecify.annotations.Nullable;

/**
 * What a farmer grows, resolved from its permissions. It is the only place that reads the
 * {@code ONLY_RECOLT_*} permissions.
 * <p>
 * Declaration order is the precedence if a minion holds several of them.
 */
public enum FarmSpecialty {
    NETHER_WART(MinionPermission.ONLY_RECOLT_NETHER_WART, Items.NETHER_WART),
    KELP(MinionPermission.ONLY_RECOLT_KELP, Items.KELP),
    FIELD(null, null);

    private final @Nullable MinionPermission permission;
    private final @Nullable Item item;

    FarmSpecialty(@Nullable MinionPermission permission, @Nullable Item item) {
        this.permission = permission;
        this.item = item;
    }

    /**
     * Resolves the specialty of a minion.
     *
     * @param minion the farmer to inspect
     * @return the first specialty whose permission the minion holds, otherwise {@link #FIELD}
     */
    public static FarmSpecialty of(AbstractMinion minion) {
        for (FarmSpecialty specialty : values()) {
            if (specialty.permission != null && minion.hasPermission(specialty.permission)) {
                return specialty;
            }
        }
        return FIELD;
    }

    /**
     * @return the single item this specialty plants and keeps, or {@code null} for {@link #FIELD}
     */
    public @Nullable Item item() {
        return item;
    }

    /**
     * @return {@code true} if this specialty works on farmland (tilling and bone meal apply)
     */
    public boolean usesFarmland() {
        return this == FIELD;
    }
}