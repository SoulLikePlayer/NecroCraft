package net.necrocraft.event;

import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Minions are big enough (zombie/skeleton hitbox) to trample farmland when they
 * jump onto it while pathing through the field. This keeps the field intact.
 */
@EventBusSubscriber(modid = NecroCraft.MODID)
public final class MinionFarmlandEvents {
    private MinionFarmlandEvents() {
    }

    @SubscribeEvent
    public static void onFarmlandTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getEntity() instanceof AbstractMinion) {
            event.setCanceled(true);
        }
    }
}