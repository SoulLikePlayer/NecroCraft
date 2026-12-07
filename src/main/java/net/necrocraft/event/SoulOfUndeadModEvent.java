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
import net.minecraft.world.entity.LivingEntity;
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
            LivingEntity entity = event.getEntity();
            Holder<MobEffect> effect = event.getEffect();

            if (isProtectedEffect(entity, effect)) {
                event.setCanceled(true);
                return;
            }

            if (effect.is(ModMobEffects.SOUL_OF_UNDEAD)
                    && entity.getUseItem().is(Items.MILK_BUCKET)) {
                event.setCanceled(true);
            }
        }


        @SubscribeEvent
    public static void onMobEatGoldenApple(LivingEntityUseItemEvent.Finish event){
        ItemStack item = event.getItem();
        LivingEntity entity = event.getEntity();
        Level level = event.getEntity().level();

        if(item.is(Items.GOLDEN_APPLE)
                && entity.hasEffect(MobEffects.WEAKNESS)
                && entity.hasEffect(ModMobEffects.SOUL_OF_UNDEAD)
                && !entity.hasEffect(ModMobEffects.POWER_OF_NECROMANCER)){

            if(entity instanceof ServerPlayer player){
                AdvancementUtil.grant(player, "dont_repeat_this_mistake");
            }

            entity.removeEffect(ModMobEffects.SOUL_OF_UNDEAD);
            entity.removeEffect(MobEffects.WEAKNESS);
            entity.removeEffect(MobEffects.ABSORPTION);

            level.playSound(
                    entity,
                    entity.getX(),
                    entity.getY(),
                    entity.getZ(),
                    SoundEvents.ZOMBIE_VILLAGER_CURE,
                    SoundSource.PLAYERS
            );
        }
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
        if (effect.is(ModMobEffects.POWER_OF_NECROMANCER)) return true;

        return effect.is(ModMobEffects.SOUL_OF_UNDEAD)
                && entity.hasEffect(ModMobEffects.POWER_OF_NECROMANCER);
    }
}