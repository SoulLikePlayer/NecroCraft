package net.necrocraft.world.item.equipment.bow;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.core.NecroCraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import org.jetbrains.annotations.NotNull;

@EventBusSubscriber(modid = NecroCraft.MODID)
public class SandBowItem extends BowItem {
    private static final String SANDSTORM_TAG = NecroCraft.MODID + ":sandstorm";

    private static final float RADIUS = 2.5F;
    private static final int STORM_DURATION = 60;
    private static final int SLOWNESS_DURATION = 60;
    private static final int SLOWNESS_AMPLIFIER = 1;

    public SandBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull AbstractArrow customArrow(@NotNull AbstractArrow arrow, @NotNull ItemStack projectileStack, ItemStack weaponStack) {
        AbstractArrow result = super.customArrow(arrow, projectileStack, weaponStack);
        if (result.isCritArrow() || !(result.getOwner() instanceof Player)) {
            result.getPersistentData().putBoolean(SANDSTORM_TAG, true);
        }
        return result;
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        Level level = projectile.level();

        if (level.isClientSide() || !projectile.getPersistentData().getBooleanOr(SANDSTORM_TAG, false)) {
            return;
        }
        projectile.getPersistentData().remove(SANDSTORM_TAG);

        Vec3 pos = event.getRayTraceResult().getLocation();
        AreaEffectCloud storm = new AreaEffectCloud(level, pos.x, pos.y, pos.z);
        if (projectile.getOwner() instanceof LivingEntity owner) {
            storm.setOwner(owner);
        }
        storm.setRadius(RADIUS);
        storm.setDuration(STORM_DURATION);
        storm.setWaitTime(0);
        storm.setCustomParticle(new BlockParticleOption(
                ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()));
        storm.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOWNESS_DURATION, SLOWNESS_AMPLIFIER));
        level.addFreshEntity(storm);

        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.SAND_BREAK, SoundSource.NEUTRAL, 1.0F, 0.6F);
    }
}