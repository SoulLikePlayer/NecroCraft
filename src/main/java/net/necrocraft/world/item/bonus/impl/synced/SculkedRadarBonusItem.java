package net.necrocraft.world.item.bonus.impl.synced;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ShriekParticleOption;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusTrigger;
import net.necrocraft.world.item.bonus.BonusType;
import net.neoforged.neoforge.event.level.NoteBlockEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

public class SculkedRadarBonusItem extends AbstractBonusItem {
    private static final double ENNEMIES_DETECTOR_RADIUS = 16.0D;
    private static final int SCAN_INTERVAL_TICKS = 100;

    public SculkedRadarBonusItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull BonusType getBonusTypes() {
        return BonusType.PASSIVE;
    }

    @Override
    public @NotNull BonusTrigger getBonusTrigger() {
        return BonusTrigger.ON_TICK;
    }

    private @Nullable List<Monster> getMonsterAroundTheMinion(@NotNull AbstractMinion minion){

        return minion.level().getEntitiesOfClass(
                Monster.class,
                minion.getBoundingBox().inflate(ENNEMIES_DETECTOR_RADIUS),
                Monster::isAlive
        );
    }

    private @Nullable List<AbstractMinion> getMinionAroundTheMinion(@NotNull AbstractMinion minion){

        return minion.level().getEntitiesOfClass(
                AbstractMinion.class,
                minion.getBoundingBox().inflate(ENNEMIES_DETECTOR_RADIUS),
                AbstractMinion::isAlive
        );
    }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {
        if (!(minion.getOwner() instanceof ServerPlayer player) || minion.getNemesis()) {
            return;
        }

        if (minion.tickCount % SCAN_INTERVAL_TICKS != 0) {
            return;
        }

        List<Monster> monsters = getMonsterAroundTheMinion(minion);

        if(monsters != null) {
            monsters.stream()
                    .min(Comparator.comparingDouble(minion::distanceToSqr))
                    .ifPresent(monster -> {
                        BlockPos pos = monster.blockPosition();
                        player.sendOverlayMessage(Component.translatable(
                                "message.necrocraft.sculk_radar.detected",
                                minion.getDisplayName(),
                                monster.getDisplayName()
                        ));
                    });

            if(minion.level() instanceof ServerLevel level) {
                level.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK,
                        player.getSoundSource(), 2.0F, 0.8F);

                for (int i = 0; i < 4; i++) {
                    level.sendParticles(new ShriekParticleOption(i * 5),
                            minion.getX(), minion.getEyeY(), minion.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }

        }
    }

    @Override
    public void applySyncedEffect(@NotNull AbstractMinion minion) {
        if (!(minion.getOwner() instanceof ServerPlayer) || minion.getNemesis()) {
            return;
        }

        if (minion.tickCount % SCAN_INTERVAL_TICKS != 0) {
            return;
        }

        List<Monster> monsters = getMonsterAroundTheMinion(minion);
        List<AbstractMinion> minions = getMinionAroundTheMinion(minion);

        if(monsters != null) {
            boolean target = false;

            for (Monster monster : monsters) {
                monster.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, true, true, true));

                if(!target && minions != null){
                    for(AbstractMinion otherMinion : minions){
                        otherMinion.setTarget(monster);
                    }
                }
            }
        }
    }
}