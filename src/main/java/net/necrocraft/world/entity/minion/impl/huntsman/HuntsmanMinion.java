package net.necrocraft.world.entity.minion.impl.huntsman;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.necrocraft.world.entity.minion.impl.SkeletonMinion;
import net.necrocraft.world.item.ModItems;
import org.jetbrains.annotations.NotNull;

public class HuntsmanMinion extends SkeletonMinion {

    static {
        SYNCED_BONUS.add(ModItems.SKELETON_WOLF_INVOCATION_BONUS_ITEM);
    }
    /**
     * @param type  the entity type this minion is instantiated from
     * @param level the level the minion is created in
     */
    public HuntsmanMinion(EntityType<? extends @NotNull PathfinderMob> type, Level level) {
        super(type, level);
    }
}
