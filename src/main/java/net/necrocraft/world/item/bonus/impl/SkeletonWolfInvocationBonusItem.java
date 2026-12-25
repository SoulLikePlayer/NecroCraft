package net.necrocraft.world.item.bonus.impl;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.necrocraft.world.entity.ModEntity;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.monster.skeleton.SkeletonWolf;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusTrigger;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

public class SkeletonWolfInvocationBonusItem extends AbstractBonusItem {

    private static final int WOLF_COUNT = 3;
    private static final int WOLF_LIFETIME = 20 * 15;
    private static final int COOLDOWN = 20 * 60;
    private static final int USE_DURATION = 20 * 7;
    private static final float SOUND_RANGE = 256.0F;
    private static final int HORN_VARIANT = 5;
    private static final double SPAWN_RADIUS = 2.0D;

    public SkeletonWolfInvocationBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        playHorn(level, player);
        player.getCooldowns().addCooldown(stack, COOLDOWN);
        player.awardStat(Stats.ITEM_USED.get(this));

        if (level instanceof ServerLevel serverLevel) {
            summonWolves(serverLevel, player, player, true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity user) {
        return USE_DURATION;
    }

    @Override
    public @NotNull ItemUseAnimation getUseAnimation(@NotNull ItemStack stack) {
        return ItemUseAnimation.TOOT_HORN;
    }

    private static void playHorn(Level level, Player player) {
        SoundEvent sound = SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(HORN_VARIANT).value();
        level.playSound(player, player, sound, SoundSource.RECORDS, SOUND_RANGE / 16.0F, 1.0F);
        level.gameEvent(GameEvent.INSTRUMENT_PLAY, player.position(), GameEvent.Context.of(player));
    }

    private static void summonWolves(ServerLevel level, LivingEntity center, LivingEntity master, boolean hornPlayed) {
        for (int i = 0; i < WOLF_COUNT; i++) {
            SkeletonWolf wolf = ModEntity.SKELETON_WOLF.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (wolf == null) continue;

            double angle = 2.0D * Math.PI * i / WOLF_COUNT;
            wolf.snapTo(
                    center.getX() + Math.cos(angle) * SPAWN_RADIUS,
                    center.getY(),
                    center.getZ() + Math.sin(angle) * SPAWN_RADIUS,
                    center.getYRot(), 0.0F);

            if (!level.noCollision(wolf)) {
                wolf.snapTo(center.getX(), center.getY(), center.getZ(), center.getYRot(), 0.0F);
            }

            wolf.setMaster(master);

            if(hornPlayed) {
                wolf.setLifetime(WOLF_LIFETIME);
            }

            level.addFreshEntity(wolf);
            wolf.spawnSoulFlames(level);
        }
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.PASSIVE;
    }

    @Override
    public @NotNull BonusTrigger getBonusTrigger() {
        return BonusTrigger.ON_SPAWN;
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {
        if (minion.level() instanceof ServerLevel serverLevel) {
            summonWolves(serverLevel, minion, minion, false);
        }
    }
}