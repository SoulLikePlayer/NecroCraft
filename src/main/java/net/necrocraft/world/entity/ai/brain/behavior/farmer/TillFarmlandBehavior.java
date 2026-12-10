package net.necrocraft.world.entity.ai.brain.behavior.farmer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.necrocraft.util.FarmingUtil;
import net.necrocraft.world.entity.ai.brain.behavior.AbstractWorkBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.MinionPermission;

/**
 * Brain port of {@code TillFarmlandGoal}: a minion with the auto-till bonus and a
 * hoe grows a field outward from its water source, one tile at a time, until the
 * soil would no longer be hydrated; each tilled tile is planted right away with the
 * crop that best fits its neighbours (see {@link FarmPlanner#chooseCrop}).
 * <p>
 * A tile is only tilled if it would actually be a good crop tile:
 * <ul>
 *     <li>hydrated, with the exact vanilla rule (4 blocks around, same level or one above,
 *     flowing water and modded fluids included);</li>
 *     <li>bright enough for crops to grow (raw light &gt;= 9 above it);</li>
 *     <li>touching existing farmland or water, so the field stays contiguous (moist
 *     neighbouring farmland speeds up every crop) and no stray patches appear.</li>
 * </ul>
 * Like the goal, this does NOT require the minion to be sedentary.
 */
public class TillFarmlandBehavior extends AbstractWorkBehavior {
    private static final int VERTICAL_RADIUS = 1;

    public TillFarmlandBehavior(double speedModifier, int horizontalRadius) {
        super(speedModifier, horizontalRadius, VERTICAL_RADIUS);
    }

    @Override
    protected boolean canWork(AbstractMinion minion) {
        return minion.hasPermission(MinionPermission.AUTO_TILL) && FarmPlanner.hasHoe(minion);
    }

    @Override
    protected boolean isValidTarget(Level level, BlockPos pos) {
        return canTillAt(level, pos);
    }

    public static boolean canTillAt(Level level, BlockPos pos) {
        if (!FarmingUtil.isTillableSoil(level.getBlockState(pos))) {
            return false;
        }
        BlockPos above = pos.above();
        if (!level.getBlockState(above).isAir()) {
            return false;
        }
        return FarmPlanner.isHydratable(level, pos)
                && FarmPlanner.hasEnoughLight(level, above)
                && touchesFieldOrWater(level, pos)
                && !FarmPlanner.wouldSmotherStem(level, above);
    }

    @Override
    protected void work(ServerLevel level, AbstractMinion minion, BlockPos pos) {
        if (!isValidTarget(level, pos) || !FarmPlanner.damageHoe(level, minion)) {
            return;
        }

        level.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState());
        level.playSound(null, pos, SoundEvents.HOE_TILL, SoundSource.NEUTRAL, 1.0F, 1.0F);

        FarmPlanner.plantBest(level, minion, pos.above());
    }

    private static boolean touchesFieldOrWater(Level level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos neighbour = pos.offset(dx, 0, dz);
                if (level.getBlockState(neighbour).is(Blocks.FARMLAND) || FarmPlanner.isWater(level, neighbour)) {
                    return true;
                }
            }
        }
        return false;
    }
}