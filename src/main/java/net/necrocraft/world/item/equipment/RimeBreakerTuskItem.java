package net.necrocraft.world.item.equipment;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.world.entity.ModEntity;
import net.necrocraft.world.entity.monster.skeleton.RimeBreaker;
import org.jetbrains.annotations.NotNull;

public class RimeBreakerTuskItem extends InstrumentItem {

    private static final int COOLDOWN = 20 * 60;
    private static final double SPAWN_GAP = 1.5D;

    public RimeBreakerTuskItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        RimeBreaker breaker = ModEntity.RIMEBREAKER.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (breaker == null) return InteractionResult.FAIL;

        Vec3 direction = Vec3.directionFromRotation(0.0F, player.getYRot());
        Vec3 spawn = player.position().add(direction.scale(breaker.getBbWidth() / 2.0D + SPAWN_GAP));
        breaker.snapTo(spawn.x, spawn.y, spawn.z, player.getYRot(), 0.0F);

        if (!level.noCollision(breaker)) return InteractionResult.FAIL;

        InteractionResult result = super.use(level, player, hand);
        if (!result.consumesAction()) return result;

        player.getCooldowns().addCooldown(stack, COOLDOWN);

        if (level instanceof ServerLevel serverLevel) {
            breaker.summon(player, direction);
            serverLevel.addFreshEntity(breaker);
        }
        return result;
    }
}