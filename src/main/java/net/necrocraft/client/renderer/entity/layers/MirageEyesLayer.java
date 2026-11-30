package net.necrocraft.client.renderer.entity.layers;

import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.necrocraft.client.model.monster.phantom.MirageModel;
import net.necrocraft.client.renderer.entity.state.MirageRenderState;
import net.necrocraft.core.NecroCraft;
import org.jetbrains.annotations.NotNull;

public class MirageEyesLayer extends EyesLayer<@NotNull MirageRenderState, @NotNull MirageModel> {
    private static final RenderType MIRAGE_EYES = RenderTypes.eyes(Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/mirage/mirage_eyes.png"));

    public MirageEyesLayer(RenderLayerParent<@NotNull MirageRenderState, @NotNull MirageModel> renderer) {
        super(renderer);
    }

    public RenderType renderType() {
        return MIRAGE_EYES;
    }
}
