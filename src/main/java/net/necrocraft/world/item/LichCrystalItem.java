package net.necrocraft.world.item;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.necrocraft.world.entity.LichCrystal;

import java.util.List;

public class LichCrystalItem  extends Item {
    public LichCrystalItem(Item.Properties properties) {
        super(properties);
    }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockPos above = pos.above();
        if (!level.isEmptyBlock(above)) {
            return InteractionResult.FAIL;
        } else {
            double x = (double)above.getX();
            double y = (double)above.getY();
            double z = (double)above.getZ();
            List<Entity> entities = level.getEntities((Entity)null, new AABB(x, y, z, x + (double)1.0F, y + (double)2.0F, z + (double)1.0F));
            if (!entities.isEmpty()) {
                return InteractionResult.FAIL;
            } else {
                if (level instanceof ServerLevel) {
                    LichCrystal crystal = new LichCrystal(level, x + (double) 0.5F, y, z + (double) 0.5F);
                    level.addFreshEntity(crystal);

                    context.getItemInHand().shrink(1);
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return InteractionResult.PASS;
    }
}
