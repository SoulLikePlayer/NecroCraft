package net.necrocraft.client.renderer.entity;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.SkeletonClothingLayer;
import net.minecraft.resources.Identifier;
import net.necrocraft.client.model.minion.skeleton.BoggedMinionModel;
import net.necrocraft.client.renderer.entity.layers.SkeletonMinionClothingLayer;
import net.necrocraft.client.renderer.entity.state.SkeletonMinionRenderState;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.minion.impl.bogged.BoggedMinion;
import net.necrocraft.world.entity.minion.impl.huntsman.HuntsmanMinion;
import org.jetbrains.annotations.NotNull;

public class HuntsmanMinionRenderer extends AbstractSkeletonMinionRenderer<HuntsmanMinion, SkeletonMinionRenderState> {
    private static final Identifier HUNTSMAN_SKELETON_LOCATION = Identifier.fromNamespaceAndPath(NecroCraft.MODID,"textures/entity/huntsman/huntsman_minion.png");
    private static final Identifier HUNTSMAN_OUTER_LAYER_LOCATION = Identifier.fromNamespaceAndPath(NecroCraft.MODID,"textures/entity/huntsman/huntsman_overlay.png");

    public HuntsmanMinionRenderer(EntityRendererProvider.Context context) {
        super(context, ModelLayers.SKELETON, ModelLayers.SKELETON_ARMOR);
        this.addLayer(new SkeletonMinionClothingLayer<>(this, context.getModelSet(), ModelLayers.STRAY_OUTER_LAYER, HUNTSMAN_OUTER_LAYER_LOCATION));
    }

    public @NotNull Identifier getTextureLocation(SkeletonMinionRenderState state) {
        return HUNTSMAN_SKELETON_LOCATION;
    }

    public SkeletonMinionRenderState createRenderState() {
        return new SkeletonMinionRenderState();
    }
}