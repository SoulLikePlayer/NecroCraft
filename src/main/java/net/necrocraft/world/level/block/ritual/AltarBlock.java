package net.necrocraft.world.level.block.ritual;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.necrocraft.util.AdvancementUtil;
import net.necrocraft.world.level.block.entity.AltarBlockEntity;
import net.necrocraft.world.level.block.entity.ItemHolderBlockEntity;
import net.necrocraft.world.level.block.entity.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

public class AltarBlock extends ItemHolderBlock {
    public static final MapCodec<AltarBlock> CODEC = simpleCodec(AltarBlock::new);

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    public AltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AltarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.ALTAR.get()) return null;
        return (l, p, s, be) -> ((AltarBlockEntity) be).serverTick((ServerLevel) l);
    }

    @Override
    protected boolean isLocked(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AltarBlockEntity altar && altar.isRitualActive();
    }

    @Override
    protected void onEmptyHand(ServerLevel level, BlockPos pos, Player player, ItemHolderBlockEntity be) {
        if (!player.isShiftKeyDown() && be instanceof AltarBlockEntity altar && altar.tryStartRitual(level, player)) {
            if (player instanceof ServerPlayer serverPlayer) {
                AdvancementUtil.grant(serverPlayer, "first_pact");
            }
            return;
        }
        super.onEmptyHand(level, pos, player, be);
    }
}