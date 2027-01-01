package net.necrocraft.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.model.monster.ravager.RavagerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.state.RavagerRenderState;
import net.minecraft.resources.Identifier;
import net.necrocraft.client.model.monster.RimeBreakerModel;
import net.necrocraft.client.renderer.entity.state.RimeBreakerRenderState;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.monster.skeleton.RimeBreaker;
import org.jetbrains.annotations.NotNull;

public class RimeBreakerRenderer extends MobRenderer<@NotNull RimeBreaker, @NotNull RavagerRenderState, @NotNull RavagerModel> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            NecroCraft.MODID, "textures/entity/rime_breaker/rime_breaker.png");
    private static final Identifier STUNNED_TEXTURE = Identifier.fromNamespaceAndPath(
            NecroCraft.MODID, "textures/entity/rime_breaker/rime_breaker_stunned.png");
    private static final RenderType EYES = RenderTypes.eyes(Identifier.fromNamespaceAndPath(
            NecroCraft.MODID, "textures/entity/rime_breaker/rime_breaker_eyes.png"));

    public RimeBreakerRenderer(EntityRendererProvider.Context context) {
        super(context, new RimeBreakerModel(context.bakeLayer(RimeBreakerModel.LAYER)), 1.1F);
        this.addLayer(new Eyes(this));
    }

    @Override
    public RavagerRenderState createRenderState() {
        return new RimeBreakerRenderState();
    }

    @Override
    public void extractRenderState(RimeBreaker entity, RavagerRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        float time = entity.getPhaseTicks() + partialTick;
        state.roarAnimation = entity.getPhase() == 1 ? Math.min(time / 20.0F, 1.0F) : 0.0F;
        state.stunnedTicksRemaining = entity.getPhase() == 3 ? Math.max(50.0F - time, 0.0F) : 0.0F;
        state.attackTicksRemaining = 0.0F;
        if (state instanceof RimeBreakerRenderState rime) {
            rime.phase = entity.getPhase();
            rime.phaseTime = time;
        }
    }

    @Override
    public @NotNull Identifier getTextureLocation(RavagerRenderState state) {
        return isStunned(state) ? STUNNED_TEXTURE : TEXTURE;
    }

    private static boolean isStunned(RavagerRenderState state) {
        return state instanceof RimeBreakerRenderState rime && rime.phase == RimeBreakerRenderState.STUNNED;
    }

    private static class Eyes extends EyesLayer<@NotNull RavagerRenderState, @NotNull RavagerModel> {
        Eyes(RenderLayerParent<@NotNull RavagerRenderState, @NotNull RavagerModel> parent) {
            super(parent);
        }

        @Override
        public void submit(@NotNull PoseStack poseStack, @NotNull SubmitNodeCollector collector, int light,
                           RavagerRenderState state, float yRot, float xRot) {
            if (!isStunned(state)) {
                super.submit(poseStack, collector, light, state, yRot, xRot);
            }
        }

        @Override
        public @NotNull RenderType renderType() {
            return EYES;
        }
    }
}
