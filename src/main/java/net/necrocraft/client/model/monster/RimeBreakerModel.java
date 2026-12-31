package net.necrocraft.client.model.monster;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.monster.ravager.RavagerModel;
import net.minecraft.client.renderer.entity.state.RavagerRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.necrocraft.client.renderer.entity.state.RimeBreakerRenderState;
import net.necrocraft.core.NecroCraft;

public class RimeBreakerModel extends RavagerModel {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(NecroCraft.MODID, "rime_breaker"), "main");

    private final ModelPart body, neck, head, mouth;
    private final ModelPart rightFront, leftFront, rightHind, leftHind;

    public RimeBreakerModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.neck = root.getChild("neck");
        this.head = this.neck.getChild("head");
        this.mouth = this.head.getChild("mouth");
        this.rightFront = root.getChild("right_front_leg");
        this.leftFront = root.getChild("left_front_leg");
        this.rightHind = root.getChild("right_hind_leg");
        this.leftHind = root.getChild("left_hind_leg");
    }

    @Override
    public void setupAnim(RavagerRenderState state) {
        super.setupAnim(state);
        if (!(state instanceof RimeBreakerRenderState rime)) return;

        switch (rime.phase) {
            case RimeBreakerRenderState.ROAR -> animatePrepare(rime.phaseTime);
            case RimeBreakerRenderState.CHARGE -> animateCharge(rime.phaseTime);
            case RimeBreakerRenderState.STUNNED -> animateStunned(rime.phaseTime);
            default -> animateIdle(rime);
        }
    }

    private void animatePrepare(float time) {
        float blend = Math.min(time / 5.0F, 1.0F);
        this.neck.xRot += 0.18F * blend;
        this.head.xRot += 0.15F * blend;

        float cycle = (time % 10.0F) / 10.0F;
        boolean lifting = cycle < 0.4F;
        float p = lifting ? cycle / 0.4F : (cycle - 0.4F) / 0.6F;
        float angle = (lifting ? Mth.lerp(p, 0.5F, -0.45F) : Mth.lerp(p, -0.45F, 0.5F)) * blend;
        this.rightFront.xRot = angle;
        this.rightFront.y += 37.0F * (1.0F - Mth.cos(angle)); // garde le sabot au sol
        if (lifting) this.rightFront.y -= 5.0F * Mth.sin(p * Mth.PI) * blend;
    }

    private void animateCharge(float time) {
        float blend = Math.min(time / 4.0F, 1.0F);
        this.neck.xRot += 0.25F * blend;
        this.head.xRot += 0.2F * blend;
        this.mouth.xRot = 0.35F * blend;

        float run = time * 0.9F;
        float front = Mth.cos(run) * 0.8F * blend;
        float hind = Mth.cos(run + 2.2F) * 0.8F * blend;
        this.rightFront.xRot = front;
        this.leftFront.xRot = front * 0.85F;
        this.rightHind.xRot = hind;
        this.leftHind.xRot = hind * 0.85F;

        float bob = Mth.sin(run) * 1.5F * blend;
        this.body.y += bob;
        this.neck.y += bob;
    }

    private void animateStunned(float time) {
        float blend = Math.min(time / 6.0F, 1.0F) * Mth.clamp((50.0F - time) / 10.0F, 0.0F, 1.0F);
        this.neck.xRot += 0.1F * blend;
        this.head.xRot += 0.2F * blend;
        this.head.zRot = Mth.sin(time * 0.3F) * 0.25F * blend;
        this.mouth.xRot += 0.2F * blend;

        this.rightFront.zRot = 0.14F * blend;
        this.rightHind.zRot = 0.14F * blend;
        this.leftFront.zRot = -0.14F * blend;
        this.leftHind.zRot = -0.14F * blend;
    }

    private void animateIdle(RimeBreakerRenderState state) {
        float age = state.ageInTicks;
        float breath = Mth.sin(age * 0.08F);
        this.body.y += breath * 0.4F;
        this.neck.y += breath * 0.6F;
        this.mouth.xRot += (breath + 1.0F) * 0.04F;

        float shake = age % 160.0F;
        if (shake < 20.0F && state.walkAnimationSpeed < 0.1F) {
            this.head.zRot = Mth.sin(shake * 1.6F) * 0.22F * Mth.sin(shake / 20.0F * Mth.PI);
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(27, 35).addBox(-3F, 1F, -18F, 6F, 6F, 18F)
                        .texOffs(0, 78).addBox(-5F, -1F, -13F, 10F, 9F, 3F)
                        .texOffs(0, 78).addBox(-5F, -1F, -8F, 10F, 9F, 3F)
                        .texOffs(0, 78).addBox(-5F, -1F, -3F, 10F, 9F, 3F),
                PartPose.offset(0F, -7F, 5.5F));

        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8F, -20F, -14F, 16F, 18F, 16F)
                        .texOffs(27, 78).addBox(-9F, -23F, -17F, 18F, 8F, 4F)
                        .texOffs(72, 78).addBox(-2F, -15F, -16F, 4F, 10F, 2F)
                        .texOffs(133, 91).addBox(-6F, -2F, -14F, 12F, 2F, 0F)
                        .texOffs(85, 78).addBox(-12F, -21F, -11F, 5F, 6F, 6F)
                        .texOffs(87, 61).addBox(-14F, -20F, -7F, 4F, 5F, 10F)
                        .texOffs(116, 61).addBox(-14F, -15F, -1F, 4F, 10F, 4F)
                        .texOffs(108, 78).addBox(-14F, -8F, -9F, 3F, 3F, 8F)
                        .texOffs(11, 91).addBox(-13F, -8F, -13F, 2F, 2F, 4F)
                        .texOffs(24, 91).addBox(-7F, -26F, -16F, 2F, 3F, 2F)
                        .texOffs(85, 78).mirror().addBox(7F, -21F, -11F, 5F, 6F, 6F).mirror(false)
                        .texOffs(87, 61).mirror().addBox(10F, -20F, -7F, 4F, 5F, 10F).mirror(false)
                        .texOffs(116, 61).mirror().addBox(10F, -15F, -1F, 4F, 10F, 4F).mirror(false)
                        .texOffs(108, 78).mirror().addBox(11F, -8F, -9F, 3F, 3F, 8F).mirror(false)
                        .texOffs(11, 91).mirror().addBox(11F, -8F, -13F, 2F, 2F, 4F).mirror(false)
                        .texOffs(24, 91).mirror().addBox(5F, -26F, -16F, 2F, 3F, 2F).mirror(false)
                        .texOffs(238, 78).addBox(-1F, -28F, -16F, 2F, 5F, 2F),
                PartPose.offset(0F, 16F, -17F));

        PartDefinition mouth = head.addOrReplaceChild("mouth", CubeListBuilder.create()
                        .texOffs(76, 35).addBox(-7F, 0F, -16F, 14F, 3F, 16F)
                        .texOffs(229, 78).addBox(-8F, -4F, -17F, 2F, 6F, 2F)
                        .texOffs(229, 78).mirror().addBox(6F, -4F, -17F, 2F, 6F, 2F).mirror(false),
                PartPose.offset(0F, -2F, 2F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(132, 0).addBox(-4F, -9F, -8F, 8F, 14F, 17F)
                        .texOffs(33, 91).addBox(-7F, -11F, -7F, 14F, 2F, 3F)
                        .texOffs(137, 35).addBox(-7F, -9F, -7F, 2F, 16F, 3F)
                        .texOffs(137, 35).mirror().addBox(5F, -9F, -7F, 2F, 16F, 3F).mirror(false)
                        .texOffs(68, 91).addBox(-5F, 7F, -7F, 10F, 2F, 3F)
                        .texOffs(33, 91).addBox(-7F, -11F, -2F, 14F, 2F, 3F)
                        .texOffs(137, 35).addBox(-7F, -9F, -2F, 2F, 16F, 3F)
                        .texOffs(137, 35).mirror().addBox(5F, -9F, -2F, 2F, 16F, 3F).mirror(false)
                        .texOffs(68, 91).addBox(-5F, 7F, -2F, 10F, 2F, 3F)
                        .texOffs(33, 91).addBox(-7F, -11F, 3F, 14F, 2F, 3F)
                        .texOffs(137, 35).addBox(-7F, -9F, 3F, 2F, 16F, 3F)
                        .texOffs(137, 35).mirror().addBox(5F, -9F, 3F, 2F, 16F, 3F).mirror(false)
                        .texOffs(68, 91).addBox(-5F, 7F, 3F, 10F, 2F, 3F)
                        .texOffs(65, 0).addBox(-2F, -13F, -8F, 4F, 3F, 29F)
                        .texOffs(183, 0).addBox(-6F, -10F, 9F, 12F, 13F, 12F)
                        .texOffs(218, 78).addBox(-1F, -19F, -7F, 2F, 6F, 3F)
                        .texOffs(0, 91).addBox(-1F, -17F, 10F, 2F, 4F, 3F)
                        .texOffs(218, 78).addBox(-1F, -19F, 15F, 2F, 6F, 3F)
                        .texOffs(183, 61).addBox(-8F, -14F, -3F, 16F, 1F, 12F)
                        .texOffs(0, 35).addBox(-9F, -14F, -3F, 1F, 13F, 12F)
                        .texOffs(0, 35).mirror().addBox(8F, -14F, -3F, 1F, 13F, 12F).mirror(false)
                        .texOffs(131, 78).addBox(-5F, -16F, -1F, 10F, 2F, 8F)
                        .texOffs(95, 91).addBox(-5F, -18F, 6F, 10F, 2F, 2F)
                        .texOffs(120, 91).addBox(-2F, -17F, -2F, 4F, 1F, 2F),
                PartPose.offset(0F, 0F, 0F));

        PartDefinition rightHindLeg = root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(181, 35).addBox(-4F, -2F, -4F, 8F, 9F, 8F)
                        .texOffs(35, 61).addBox(-2F, 7F, -2F, 4F, 12F, 4F)
                        .texOffs(193, 78).addBox(-3F, 18F, -3F, 6F, 4F, 6F)
                        .texOffs(158, 61).addBox(-3F, 22F, -3F, 6F, 8F, 6F)
                        .texOffs(52, 61).addBox(-4F, 30F, -5F, 8F, 7F, 9F),
                PartPose.offset(-8F, -13F, 18F));

        PartDefinition leftHindLeg = root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(181, 35).mirror().addBox(-4F, -2F, -4F, 8F, 9F, 8F).mirror(false)
                        .texOffs(35, 61).mirror().addBox(-2F, 7F, -2F, 4F, 12F, 4F).mirror(false)
                        .texOffs(193, 78).mirror().addBox(-3F, 18F, -3F, 6F, 4F, 6F).mirror(false)
                        .texOffs(158, 61).mirror().addBox(-3F, 22F, -3F, 6F, 8F, 6F).mirror(false)
                        .texOffs(52, 61).mirror().addBox(-4F, 30F, -5F, 8F, 7F, 9F).mirror(false),
                PartPose.offset(8F, -13F, 18F));

        PartDefinition rightFrontLeg = root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(148, 35).addBox(-4F, -2F, -4F, 8F, 9F, 8F)
                        .texOffs(214, 35).addBox(-2F, 7F, -2F, 4F, 12F, 4F)
                        .texOffs(168, 78).addBox(-3F, 18F, -3F, 6F, 4F, 6F)
                        .texOffs(133, 61).addBox(-3F, 22F, -3F, 6F, 8F, 6F)
                        .texOffs(0, 61).addBox(-4F, 30F, -5F, 8F, 7F, 9F),
                PartPose.offset(-8F, -13F, -5F));

        PartDefinition leftFrontLeg = root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(148, 35).mirror().addBox(-4F, -2F, -4F, 8F, 9F, 8F).mirror(false)
                        .texOffs(214, 35).mirror().addBox(-2F, 7F, -2F, 4F, 12F, 4F).mirror(false)
                        .texOffs(168, 78).mirror().addBox(-3F, 18F, -3F, 6F, 4F, 6F).mirror(false)
                        .texOffs(133, 61).mirror().addBox(-3F, 22F, -3F, 6F, 8F, 6F).mirror(false)
                        .texOffs(0, 61).mirror().addBox(-4F, 30F, -5F, 8F, 7F, 9F).mirror(false),
                PartPose.offset(8F, -13F, -5F));

        return LayerDefinition.create(mesh, 256, 256);
    }
}
