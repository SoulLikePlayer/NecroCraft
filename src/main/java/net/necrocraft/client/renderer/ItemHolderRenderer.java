package net.necrocraft.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.world.level.block.entity.AltarBlockEntity;
import net.necrocraft.world.level.block.entity.ItemHolderBlockEntity;
import org.jetbrains.annotations.Nullable;

public class ItemHolderRenderer<T extends ItemHolderBlockEntity> implements BlockEntityRenderer<T, ItemHolderRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public ItemHolderRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState item = new ItemStackRenderState();
        public float age;
        public double height;
        public boolean active;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T be, State state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPos, crumbling);
        state.item.clear();
        if (be.getLevel() == null || be.isEmpty()) return;

        itemModelResolver.updateForTopItem(state.item, be.getStack(), ItemDisplayContext.GROUND,
                be.getLevel(), null, (int) be.getBlockPos().asLong());
        state.age = be.getLevel().getGameTime() + partialTick;
        state.height = be.getDisplayHeight();
        state.active = be instanceof AltarBlockEntity altar && altar.isRitualActive();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState cameraRenderState) {
        if (state.item.isEmpty()) return;

        poseStack.pushPose();
        float bob = (float) Math.sin(state.age / 10.0F) * 0.05F;
        poseStack.translate(0.5D, state.height + bob, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.age * (state.active ? 8.0F : 2.0F)));
        poseStack.scale(0.6F, 0.6F, 0.6F);
        state.item.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}