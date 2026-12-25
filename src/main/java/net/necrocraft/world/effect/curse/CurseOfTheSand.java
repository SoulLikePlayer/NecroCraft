package net.necrocraft.world.effect.curse;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

/**
 * Curse of the Sand: the victim is weighed down (slower, lower jumps) and,
 * while standing on sand, is slowly swallowed by it and takes damage.
 */
public class CurseOfTheSand extends MobEffect {
    private static final int INTERVAL = 40;
    private static final float SAND_DAMAGE = 1.0F;

    public CurseOfTheSand(MobEffectCategory category, int color) {
        super(category, color);

        this.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                Identifier.fromNamespaceAndPath("necrocraft", "effect.sand_curse_speed"),
                -0.20D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.JUMP_STRENGTH,
                Identifier.fromNamespaceAndPath("necrocraft", "effect.sand_curse_jump"),
                -0.30D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplifier) {
        return tickCount % INTERVAL == 0;
    }

    @Override
    public boolean applyEffectTick(@NotNull ServerLevel level, @NotNull LivingEntity entity, int amplifier) {
        if (entity.onGround() && level.getBlockState(entity.getOnPos()).is(BlockTags.SAND)) {
            level.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()),
                    entity.getX(), entity.getY() + 0.2D, entity.getZ(),
                    20, 0.3D, 0.2D, 0.3D, 0.0D);
            entity.hurtServer(level, level.damageSources().magic(), SAND_DAMAGE * (amplifier + 1));
        }
        return true;
    }
}