package net.necrocraft.world.item.bonus.impl.synced;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.Blocks;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.impl.husk.HuskMinion;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.BonusTrigger;
import net.necrocraft.world.item.bonus.BonusType;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public class MirageMembraneBonusItem extends AbstractBonusItem {
    private static final int COOLDOWN = 300;

    public MirageMembraneBonusItem(Properties p) { super(p); }

    @Override public @NotNull BonusType getBonusTypes() { return BonusType.PASSIVE; }
    @Override public @NotNull BonusTrigger getBonusTrigger() { return BonusTrigger.ON_HIT; }

    @Override
    public void applyEffectes(@NotNull AbstractMinion minion) {
        if (!(minion.level() instanceof ServerLevel level)) return;
        if (minion.hasEffect(MobEffects.INVISIBILITY)) return;

        minion.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0));
        level.sendParticles(ParticleTypes.POOF, minion.getX(), minion.getY(0.5D), minion.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, minion.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                minion.getSoundSource(), 0.8F, 1.2F);

        for (Monster m : level.getEntitiesOfClass(Monster.class, minion.getBoundingBox().inflate(5.0D))) {
            if(m.getTarget() == minion){
                m.setTarget(null);
            }
        }
    }

    @Override
    public void applySyncedEffect(@NotNull AbstractMinion minion) {
        if (!(minion.level() instanceof ServerLevel level)) return;

        minion.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 0));
        for (LivingEntity l : level.getEntitiesOfClass(LivingEntity.class, minion.getBoundingBox().inflate(5.0D))) {
            if(Objects.equals(minion.getOwner(), l) && !minion.getNemesis()){
                break;
            }

            l.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
            l.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()),
                minion.getX(), minion.getY(0.5D), minion.getZ(), 40, 1.5, 0.5, 1.5, 0.05);
    }
}