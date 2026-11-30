package net.necrocraft.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.necrocraft.client.model.monster.phantom.MirageModel;
import net.necrocraft.client.renderer.entity.layers.MirageEyesLayer;
import net.necrocraft.client.renderer.entity.state.MirageRenderState;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.monster.phantom.Mirage;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;

public class MirageRenderer extends MobRenderer<@NotNull Mirage, @NotNull MirageRenderState, @NotNull MirageModel> {
    private static final Identifier MIRAGE_LOCATION = Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/mirage/mirage.png");

    public MirageRenderer(EntityRendererProvider.Context context) {
        super(context, new MirageModel(context.bakeLayer(ModelLayers.PHANTOM)), 0.75F);
        this.addLayer(new MirageEyesLayer(this));
    }

    public @NotNull Identifier getTextureLocation(MirageRenderState state) {
        return MIRAGE_LOCATION;
    }

    public MirageRenderState createRenderState() {
        return new MirageRenderState();
    }

    @Override
    public void extractRenderState(Mirage entity, MirageRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.flapTime = (float) entity.getUniqueFlapTickOffset() + state.ageInTicks;
        state.size = entity.getPhantomSize();
        state.illusion = entity.isIllusion();
    }

    @Override
    protected @Nullable RenderType getRenderType(MirageRenderState state, boolean isVisible,
                                                 boolean renderTranslucent, boolean appearsGlowing) {
        if (state.illusion) {
            return RenderTypes.entityTranslucent(this.getTextureLocation(state));
        }
        return super.getRenderType(state, isVisible, renderTranslucent, appearsGlowing);
    }

    @Override
    protected int getModelTint(MirageRenderState state) {
        return state.illusion ? ARGB.color(150, 235, 225, 200) : super.getModelTint(state);
    }

    protected void scale(MirageRenderState state, PoseStack poseStack) {
        float scale = 1.0F + 0.15F * (float)state.size;
        poseStack.scale(scale, scale, scale);
        poseStack.translate(0.0F, 1.3125F, 0.1875F);
    }

    protected void setupRotations(MirageRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        super.setupRotations(state, poseStack, bodyRot, entityScale);
        poseStack.mulPose(Axis.XP.rotationDegrees(state.xRot));
    }
}