package net.necrocraft.client.renderer.entity;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.AbstractSkeletonRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.SkeletonClothingLayer;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.resources.Identifier;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.monster.skeleton.Huntsman;
import org.jetbrains.annotations.NotNull;

public class HuntsmanRenderer extends AbstractSkeletonRenderer<@NotNull Huntsman, @NotNull SkeletonRenderState> {
    private static final Identifier HUNTSMAN_SKELETON_LOCATION = Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/huntsman/huntsman.png");
    private static final Identifier HUNTSMAN_OUTER_LAYER_LOCATION = Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/huntsman/huntsman_overlay.png");

    public HuntsmanRenderer(EntityRendererProvider.Context context) {
        super(context, ModelLayers.SKELETON, ModelLayers.SKELETON_ARMOR);
        this.addLayer(new SkeletonClothingLayer<>(this, context.getModelSet(), ModelLayers.STRAY_OUTER_LAYER, HUNTSMAN_OUTER_LAYER_LOCATION));
    }

    public @NotNull Identifier getTextureLocation(SkeletonRenderState state) {
        return HUNTSMAN_SKELETON_LOCATION;
    }

    public SkeletonRenderState createRenderState() {
        return new SkeletonRenderState();
    }
}