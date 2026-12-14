package net.necrocraft.world.level.block.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.necrocraft.world.level.block.entity.ItemHolderBlockEntity;
import org.jetbrains.annotations.NotNull;

public abstract class ItemHolderBlock extends Block implements EntityBlock {
    protected ItemHolderBlock(Properties properties) {
        super(properties);
    }

    protected abstract boolean isLocked(Level level, BlockPos pos);

    @Override
    protected @NotNull InteractionResult useItemOn(@NotNull ItemStack held, @NotNull BlockState state, Level level, @NotNull BlockPos pos,
                                                   @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ItemHolderBlockEntity be)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (isLocked(level, pos)) return InteractionResult.FAIL;
        if (held.isEmpty() || !be.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;

        if (!level.isClientSide()) {
            be.setStack(held.copyWithCount(1));
            held.consume(1, player);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                                                        Player player, @NotNull BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof ItemHolderBlockEntity be) || be.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (isLocked(level, pos)) return InteractionResult.FAIL;

        if (level instanceof ServerLevel serverLevel) {
            onEmptyHand(serverLevel, pos, player, be);
        }
        return InteractionResult.SUCCESS;
    }

    protected void onEmptyHand(ServerLevel level, BlockPos pos, Player player, ItemHolderBlockEntity be) {
        giveBack(level, pos, player, be);
    }

    protected final void giveBack(ServerLevel level, BlockPos pos, Player player, ItemHolderBlockEntity be) {
        ItemStack out = be.removeStack();
        player.getInventory().placeItemBackInInventory(out);
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}