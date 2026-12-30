package net.necrocraft.world.item.equipment.bow;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.necrocraft.core.NecroCraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = NecroCraft.MODID)
public class IceBowItem extends BowItem {
    private static final String ARROW_TAG = NecroCraft.MODID + ":frost_arrow";
    private static final String STACKS_TAG = NecroCraft.MODID + ":frost_stacks";
    private static final String EXPIRY_TAG = NecroCraft.MODID + ":frost_expiry";

    private static final int HITS_TO_FREEZE = 3;
    private static final int COMBO_WINDOW = 100;
    private static final int FREEZE_DURATION = 60;
    private static final float BONUS_DAMAGE = 6.0F;

    public IceBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow, ItemStack projectileStack, ItemStack weaponStack) {
        AbstractArrow result = super.customArrow(arrow, projectileStack, weaponStack);

        if (result.isCritArrow() || !(result.getOwner() instanceof Player)) {
            result.getPersistentData().putBoolean(ARROW_TAG, true);
        }
        return result;
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level)
                || !(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)
                || !arrow.getPersistentData().getBooleanOr(ARROW_TAG, false)
                || !target.canFreeze()) {
            return;
        }

        long now = level.getGameTime();
        var data = target.getPersistentData();
        int stacks = now <= data.getLongOr(EXPIRY_TAG, 0L) ? data.getIntOr(STACKS_TAG, 0) + 1 : 1;
        int required = target.getTicksRequiredToFreeze();

        if (stacks >= HITS_TO_FREEZE) {
            data.remove(STACKS_TAG);
            data.remove(EXPIRY_TAG);
            event.setNewDamage(event.getNewDamage() + BONUS_DAMAGE);

            target.setTicksFrozen(required + FREEZE_DURATION * 2);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, FREEZE_DURATION, 6));
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 1.0F, 1.4F);
        } else {
            data.putInt(STACKS_TAG, stacks);
            data.putLong(EXPIRY_TAG, now + COMBO_WINDOW);
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), required * stacks / HITS_TO_FREEZE));
        }

        level.sendParticles(ParticleTypes.SNOWFLAKE,
                target.getX(), target.getY(0.5), target.getZ(),
                10 * stacks, 0.3, 0.5, 0.3, 0.02);
    }
}