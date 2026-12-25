package net.necrocraft.client.renderer.entity;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.necrocraft.client.renderer.entity.state.SkeletonMinionRenderState;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.minion.impl.parched.DuneMinion;
import org.jetbrains.annotations.NotNull;

public class DuneMinionRenderer extends AbstractSkeletonMinionRenderer<DuneMinion, SkeletonMinionRenderState> {
    private static final Identifier DUNE_LOCATION = Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/parched/dune/dune.png");
    private static final Identifier NEMESIS_DUNE_LOCATION = Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/parched/dune/nemesis_dune.png");

    public DuneMinionRenderer(EntityRendererProvider.Context context) {
        super(context, ModelLayers.PARCHED, ModelLayers.PARCHED_ARMOR);
    }

    public SkeletonMinionRenderState createRenderState() {
        return new SkeletonMinionRenderState();
    }

    public @NotNull Identifier getTextureLocation(SkeletonMinionRenderState state) {
        return state.isNemesis ? NEMESIS_DUNE_LOCATION : DUNE_LOCATION;
    }
}