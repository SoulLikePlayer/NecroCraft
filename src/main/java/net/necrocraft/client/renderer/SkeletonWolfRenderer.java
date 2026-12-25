package net.necrocraft.client.renderer;

import net.minecraft.client.model.animal.wolf.AdultWolfModel;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.resources.Identifier;
import net.necrocraft.world.entity.monster.skeleton.SkeletonWolf;
import org.jetbrains.annotations.NotNull;

public class SkeletonWolfRenderer extends MobRenderer<@NotNull SkeletonWolf, @NotNull WolfRenderState, @NotNull WolfModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            "necrocraft", "textures/entity/skeleton/skeleton_wolf.png");

    public SkeletonWolfRenderer(EntityRendererProvider.Context context) {
        super(context, new AdultWolfModel(context.bakeLayer(ModelLayers.WOLF)), 0.5F);
    }

    @Override
    public WolfRenderState createRenderState() {
        return new WolfRenderState();
    }

    @Override
    public void extractRenderState(SkeletonWolf wolf, WolfRenderState state, float partialTick) {
        super.extractRenderState(wolf, state, partialTick);
        state.tailAngle = 0.63F;
    }

    @Override
    public Identifier getTextureLocation(WolfRenderState state) {
        return TEXTURE;
    }
}