package net.necrocraft.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.necrocraft.client.model.object.LichCrystalModel;
import net.necrocraft.client.renderer.entity.state.LichCrystalRenderState;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.LichCrystal;
import org.jetbrains.annotations.NotNull;

public class LichCrystalRenderer extends EntityRenderer<@NotNull LichCrystal, @NotNull LichCrystalRenderState> {
    private static final Identifier LICH_CRYSTAL_LOCATION = Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/lich_crystal/lich_crystal.png");
    private final LichCrystalModel model;

    public LichCrystalRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
        this.model = new LichCrystalModel(context.bakeLayer(ModelLayers.END_CRYSTAL));
    }

    public void submit(LichCrystalRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.scale(2.0F, 2.0F, 2.0F);
        poseStack.translate(0.0F, -0.5F, 0.0F);
        submitNodeCollector.submitModel(this.model, state, poseStack, LICH_CRYSTAL_LOCATION, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor, (ModelFeatureRenderer.CrumblingOverlay)null);
        poseStack.popPose();

        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    public static float getY(float timeInTicks) {
        float hh = Mth.sin(timeInTicks * 0.2F) / 2.0F + 0.5F;
        hh = (hh * hh + hh) * 0.4F;
        return hh - 1.4F;
    }

    public LichCrystalRenderState createRenderState() {
        return new LichCrystalRenderState();
    }

    public void extractRenderState(LichCrystal entity, LichCrystalRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.ageInTicks = (float)entity.time + partialTicks;
        state.showsBottom = entity.showsBottom();
    }

    public boolean shouldRender(LichCrystal entity, Frustum culler, double camX, double camY, double camZ) {
        return super.shouldRender(entity, culler, camX, camY, camZ);
    }
}
