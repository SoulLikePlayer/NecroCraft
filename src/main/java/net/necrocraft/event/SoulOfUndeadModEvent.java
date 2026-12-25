package net.necrocraft.event;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.necrocraft.core.ModAttachments;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.tags.ModEntityTags;
import net.necrocraft.util.AdvancementUtil;
import net.necrocraft.world.effect.ModMobEffects;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = NecroCraft.MODID)
public class SoulOfUndeadModEvent {
    private static final Map<UUID, MobEffectInstance> PENDING_SOUL_RESPAWN = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onVillagerTradeAttempt(PlayerInteractEvent.EntityInteract event){
        if(!(event.getTarget() instanceof Villager)) return;
        Player player = event.getEntity();
        if(player.hasEffect(ModMobEffects.SOUL_OF_UNDEAD)){
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMobTargetChange(LivingChangeTargetEvent event) {
        LivingEntity attacker = event.getEntity();
        LivingEntity newTarget = event.getNewAboutToBeSetTarget();
        if (!(newTarget instanceof Player player)) return;

        if (attacker.is(ModEntityTags.SOUL_OF_UNDEAD_NO_EFFECT)) return;

        if (attacker.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD)) {
            if (attacker instanceof WitherBoss) return;
            if (attacker instanceof AbstractMinion) return;
            if (player.hasEffect(ModMobEffects.SOUL_OF_UNDEAD)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMobEffectRemove(MobEffectEvent.Remove event) {
        if (isProtectedEffect(event.getEntity(), event.getEffect())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMobEatGoldenApple(LivingEntityUseItemEvent.Finish event){
        LivingEntity entity = event.getEntity();
        Level level = entity.level();
        if (level.isClientSide()) return;

        if (!event.getItem().is(Items.GOLDEN_APPLE) || !entity.hasEffect(MobEffects.WEAKNESS)) return;

        MobEffectInstance soul = entity.getEffect(ModMobEffects.SOUL_OF_UNDEAD);
        if (soul == null || !soul.isInfiniteDuration()) return;

        if (entity instanceof ServerPlayer player) {
            AdvancementUtil.grant(player, "dont_repeat_this_mistake");
        }

        int duration = 3600 + entity.getRandom().nextInt(2401);

        entity.forceAddEffect(new MobEffectInstance(
                soul.getEffect(),
                duration,
                soul.getAmplifier(),
                soul.isAmbient(),
                soul.isVisible(),
                soul.showIcon()
        ), null);

        entity.removeEffect(MobEffects.WEAKNESS);
        entity.removeEffect(MobEffects.ABSORPTION);

        level.playSound(
                null,
                entity.getX(),
                entity.getY(),
                entity.getZ(),
                SoundEvents.ZOMBIE_VILLAGER_CURE,
                SoundSource.PLAYERS
        );
    }

    @SubscribeEvent
    public static void onSoulEffectExpired(MobEffectEvent.Expired event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (instance == null || !instance.getEffect().is(ModMobEffects.SOUL_OF_UNDEAD)) return;
        event.getEntity().setData(ModAttachments.SOUL_GAUGE, 0f);
    }

    @SubscribeEvent
    public static void onVillagerTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Villager villager)) return;
        if (!(villager.level() instanceof ServerLevel level)) return;
        if (!villager.isAlive() || !villager.hasEffect(ModMobEffects.SOUL_OF_UNDEAD)) return;

        villager.removeEffect(ModMobEffects.SOUL_OF_UNDEAD);

        villager.convertTo(EntityTypes.ZOMBIE_VILLAGER, ConversionParams.single(villager, true, true), zombie -> {
            zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(zombie.blockPosition()),
                    EntitySpawnReason.CONVERSION, new Zombie.ZombieGroupData(false, true));
            zombie.setVillagerData(villager.getVillagerData());
            zombie.setGossips(villager.getGossips().copy());
            zombie.setTradeOffers(villager.getOffers().copy());
            zombie.setVillagerXp(villager.getVillagerXp());
            EventHooks.onLivingConvert(villager, zombie);
            level.levelEvent(null, 1026, zombie.blockPosition(), 0);
        });
    }

    @SubscribeEvent
    public static void onMobEffectAdded(MobEffectEvent.Added event) {
        LivingEntity entity = event.getEntity();
        if (!event.getEffectInstance().getEffect().is(ModMobEffects.SOUL_OF_UNDEAD)) return;

        entity.setData(ModAttachments.SOUL_GAUGE, 0f);
    }

    @SubscribeEvent
    public static void onMobEffectRemoveGauge(MobEffectEvent.Remove event) {
        if (!event.getEffect().is(ModMobEffects.SOUL_OF_UNDEAD)) return;
        event.getEntity().setData(ModAttachments.SOUL_GAUGE, 0f);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Villager)) return;

        DamageSource source = event.getSource();
        if (source.getEntity() instanceof Player player) {
            if (!player.hasEffect(ModMobEffects.SOUL_OF_UNDEAD)) return;

            float gauge = player.getData(ModAttachments.SOUL_GAUGE);
            gauge += 5f;
            if (gauge > 100f) gauge = 100f;
            player.setData(ModAttachments.SOUL_GAUGE, gauge);

            FoodData foodData = player.getFoodData();
            foodData.setFoodLevel(20);
            foodData.setSaturation(20f);
        }

        else if(source.getEntity() instanceof AbstractMinion minion){
            float gauge = minion.getData(ModAttachments.SOUL_GAUGE);
            gauge += 5f;
            if (gauge > 100f) gauge = 100f;
            minion.setData(ModAttachments.SOUL_GAUGE, gauge);
        }
    }

    @SubscribeEvent
    public static void onPlayerDeathCaptureSoul(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        MobEffectInstance soulEffect = player.getEffect(ModMobEffects.SOUL_OF_UNDEAD);
        if (soulEffect == null) return;

        PENDING_SOUL_RESPAWN.put(player.getUUID(), new MobEffectInstance(
                soulEffect.getEffect(),
                soulEffect.getDuration(),
                soulEffect.getAmplifier(),
                soulEffect.isAmbient(),
                soulEffect.isVisible(),
                soulEffect.showIcon()
        ));
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;

        Player newPlayer = event.getEntity();
        MobEffectInstance pending = PENDING_SOUL_RESPAWN.remove(newPlayer.getUUID());
        if (pending == null) return;

        newPlayer.addEffect(pending);
    }

    private static boolean isProtectedEffect(LivingEntity entity, Holder<@NotNull MobEffect> effect) {
        return !(entity instanceof Villager) && effect.is(ModMobEffects.SOUL_OF_UNDEAD);
    }
}