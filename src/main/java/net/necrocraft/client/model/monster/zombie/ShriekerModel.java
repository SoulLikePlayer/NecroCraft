package net.necrocraft.client.model.monster.zombie;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.resources.Identifier;
import net.necrocraft.client.renderer.entity.state.ShriekerRenderState;
import net.necrocraft.core.NecroCraft;
import org.jetbrains.annotations.NotNull;

public class ShriekerModel<S extends ShriekerRenderState> extends ZombieModel<@NotNull S> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(NecroCraft.MODID, "shrieker"), "main");
    public static final ModelLayerLocation BABY_LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(NecroCraft.MODID, "shrieker_baby"), "main");

    public ShriekerModel(ModelPart root) {
        super(root);
    }

    private static MeshDefinition createShriekerMesh(CubeDeformation g) {
        MeshDefinition mesh = HumanoidModel.createMesh(g, 0.0F);
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(32, 48)
                        .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, g),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(16, 48)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, g),
                PartPose.offset(1.9F, 12.0F, 0.0F));

        return mesh;
    }

    public static LayerDefinition createBodyLayer() {
        return LayerDefinition.create(createShriekerMesh(CubeDeformation.NONE), 64, 64);
    }

    public static LayerDefinition createBabyBodyLayer() {
        return LayerDefinition.create(createShriekerMesh(CubeDeformation.NONE), 64, 64)
                .apply(HumanoidModel.BABY_TRANSFORMER);
    }
}