package net.necrocraft.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.necrocraft.client.model.minion.FarmerHatModel;
import net.necrocraft.world.entity.minion.MinionProfession;

import java.util.function.Function;

public class ProfessionLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    private final FarmerHatModel<S> hatModel;
    private final Function<S, MinionProfession> professionGetter;

    public ProfessionLayer(RenderLayerParent<S, M> parent, EntityModelSet modelSet,
                           Function<S, MinionProfession> professionGetter) {
        super(parent);
        this.hatModel = new FarmerHatModel<>(modelSet.bakeLayer(FarmerHatModel.LAYER));
        this.professionGetter = professionGetter;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                       S state, float yRot, float xRot) {
        Identifier texture = this.professionGetter.apply(state).getTexture();
        if (texture == null || state.isInvisible) {
            return;
        }

        poseStack.pushPose();
        this.getParentModel().head.translateAndRotate(poseStack);
        renderColoredCutoutModel(this.hatModel, texture, poseStack, collector, packedLight, state, -1, 1);
        poseStack.popPose();
    }
}