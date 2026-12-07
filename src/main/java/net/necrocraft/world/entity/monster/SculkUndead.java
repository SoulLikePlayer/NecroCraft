package net.necrocraft.world.entity.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

public interface SculkUndead {
    void receiveAlert(ServerLevel level, BlockPos pos, @Nullable LivingEntity target);
}