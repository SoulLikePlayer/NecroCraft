package net.necrocraft.event;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.tags.ModEntityTags;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = NecroCraft.MODID)
public class FriendlyWardenEvent {

    private static boolean isFriendly(LivingEntity e) {
        return e != null && e.is(ModEntityTags.FRIENDLY_WARDEN);
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (isFriendly(event.getEntity()) && isFriendly(target)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onWardenTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Warden warden) || warden.level().isClientSide()) return;

        warden.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).ifPresent(target -> {
            if (isFriendly(target)) {
                warden.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                warden.clearAnger(target);
            }
        });
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker != event.getEntity()
                && isFriendly(attacker)
                && isFriendly(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}