package net.necrocraft.client.model.monster.zombie;

import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.animation.definitions.FrogAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.necrocraft.client.renderer.entity.state.CarrionToadRenderState;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.monster.zombie.CarrionToad;
import org.jetbrains.annotations.NotNull;

public class CarrionToadModel extends EntityModel<CarrionToadRenderState> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(NecroCraft.MODID, "carrion_toad"), "main");

    private final ModelPart body, head, croakingBody, leftArm, rightArm, tongue, tongueTip;
    private final ModelPart eyes, redMushroom, brownMushroom;
    private final KeyframeAnimation walk, swim, idleWater, croak;

    public CarrionToadModel(ModelPart layerRoot) {
        super(layerRoot);
        ModelPart root = layerRoot.getChild("root");
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.croakingBody = body.getChild("croaking_body");
        this.leftArm = body.getChild("left_arm");
        this.rightArm = body.getChild("right_arm");
        this.eyes = head.getChild("eyes");
        this.redMushroom = head.getChild("red_mushroom");
        this.brownMushroom = head.getChild("brown_mushroom");
        this.tongue = layerRoot.getChild("long_tongue");
        this.tongueTip = layerRoot.getChild("tongue_tip");
        this.walk = FrogAnimation.FROG_WALK.bake(root);
        this.swim = FrogAnimation.FROG_SWIM.bake(root);
        this.idleWater = FrogAnimation.FROG_IDLE_WATER.bake(root);
        this.croak = FrogAnimation.FROG_CROAK.bake(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition layerRoot = mesh.getRoot();

        PartDefinition root = layerRoot.addOrReplaceChild("root",
                CubeListBuilder.create(),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(20, 0).addBox(-3.5F, -2.0F, -8.0F, 7.0F, 3.0F, 9.0F)
                        .texOffs(34, 0).addBox(-3.5F, -1.0F, -8.0F, 7.0F, 0.0F, 9.0F),
                PartPose.offset(0.0F, -2.0F, 4.0F));
        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(41, 12).addBox(-3.5F, -1.0F, -7.0F, 7.0F, 0.0F, 9.0F)
                        .texOffs(27, 12).addBox(-3.5F, -2.0F, -7.0F, 7.0F, 3.0F, 9.0F),
                PartPose.offset(0.0F, -2.0F, -1.0F));
        PartDefinition eyes = head.addOrReplaceChild("eyes",
                CubeListBuilder.create(),
                PartPose.offset(-0.5F, 0.0F, 2.0F));
        eyes.addOrReplaceChild("right_eye",
                CubeListBuilder.create()
                        .texOffs(41, 32).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(-1.5F, -3.0F, -6.5F));
        eyes.addOrReplaceChild("left_eye",
                CubeListBuilder.create()
                        .texOffs(0, 33).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(2.5F, -3.0F, -6.5F));
        PartDefinition redMushroom = head.addOrReplaceChild("red_mushroom",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-1.8F, -2.0F, 0.0F, 0.0F, 0.0F, -0.15F));
        redMushroom.addOrReplaceChild("red_mushroom_0",
                CubeListBuilder.create()
                        .texOffs(20, 12).addBox(-2.5F, -4.0F, 0.0F, 5.0F, 4.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.7854F, 0.0F));
        redMushroom.addOrReplaceChild("red_mushroom_1",
                CubeListBuilder.create()
                        .texOffs(20, 12).addBox(-2.5F, -4.0F, 0.0F, 5.0F, 4.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7854F, 0.0F));
        PartDefinition brownMushroom = head.addOrReplaceChild("brown_mushroom",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(2.0F, -2.0F, 1.2F, 0.0F, 0.0F, 0.2F));
        brownMushroom.addOrReplaceChild("brown_mushroom_0",
                CubeListBuilder.create()
                        .texOffs(24, 17).addBox(-2.5F, -4.0F, 0.0F, 5.0F, 4.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.7854F, 0.0F));
        brownMushroom.addOrReplaceChild("brown_mushroom_1",
                CubeListBuilder.create()
                        .texOffs(24, 17).addBox(-2.5F, -4.0F, 0.0F, 5.0F, 4.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7854F, 0.0F));
        body.addOrReplaceChild("croaking_body",
                CubeListBuilder.create()
                        .texOffs(21, 32).addBox(-3.5F, -0.1F, -2.9F, 7.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, -1.0F, -5.0F));
        PartDefinition leftArm = body.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(54, 6).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 3.0F),
                PartPose.offset(4.0F, -1.0F, -6.5F));
        leftArm.addOrReplaceChild("left_hand",
                CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-4.0F, 0.01F, -4.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(0.0F, 3.0F, -1.0F));
        PartDefinition rightArm = body.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(53, 29).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 3.0F),
                PartPose.offset(-4.0F, -1.0F, -6.5F));
        rightArm.addOrReplaceChild("right_hand",
                CubeListBuilder.create()
                        .texOffs(16, 24).addBox(-4.0F, 0.01F, -5.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(0.0F, 3.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offset(3.5F, -3.0F, 4.0F));
        leftLeg.addOrReplaceChild("left_foot",
                CubeListBuilder.create()
                        .texOffs(32, 24).addBox(-4.0F, 0.01F, -4.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(2.0F, 3.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(0, 7).addBox(-2.0F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offset(-3.5F, -3.0F, 4.0F));
        rightLeg.addOrReplaceChild("right_foot",
                CubeListBuilder.create()
                        .texOffs(0, 25).addBox(-4.0F, 0.01F, -4.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(-2.0F, 3.0F, 0.0F));
        layerRoot.addOrReplaceChild("long_tongue",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, -0.5F, -16.0F, 2.0F, 1.0F, 16.0F),
                PartPose.offset(0.0F, 20.0F, -3.0F));
        layerRoot.addOrReplaceChild("tongue_tip",
                CubeListBuilder.create()
                        .texOffs(12, 35).addBox(-1.5F, -1.0F, -2.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 20.0F, -3.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    private void animateSong(float time) {
        float pose = Mth.clamp(Math.min(time / 0.5F, (6.4F - time) / 0.4F), 0.0F, 1.0F);
        pose = pose * pose * (3.0F - 2.0F * pose);
        float pulse = CarrionToad.songPulse(time);
        float tremble = Mth.sin(time * 7.0F * Mth.TWO_PI) * pulse;
        float sway = Mth.sin(time * Mth.PI / 1.1F) * 0.06F * pose;

        float lean = 0.16F * pose + 0.05F * pulse;
        body.xRot -= lean;
        body.zRot += sway;
        head.xRot -= 0.06F * pose + 0.24F * pulse + 0.015F * tremble;
        head.zRot += sway * 1.5F;

        for (ModelPart arm : new ModelPart[]{leftArm, rightArm}) {
            arm.xRot += lean;
            arm.zRot -= sway;
            arm.y += lean * 6.5F;
        }
        leftArm.y -= sway * 4.0F;
        rightArm.y += sway * 4.0F;

        eyes.y += 0.4F * pose;
        redMushroom.zRot += 0.15F * tremble;
        brownMushroom.zRot -= 0.15F * tremble;

        croakingBody.visible = pose > 0.0F;
        croakingBody.xScale = 1.0F + 0.15F * pose + 0.35F * pulse + 0.04F * tremble;
        croakingBody.yScale = 1.0F + 0.15F * pose + 0.55F * pulse + 0.08F * tremble;
        croakingBody.zScale = 1.0F + 0.15F * pose + 0.5F * pulse + 0.06F * tremble;
    }

    @Override
    public void setupAnim(@NotNull CarrionToadRenderState state) {
        super.setupAnim(state);

        if (state.isInWater) {
            swim.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 1.0F, 2.5F);
        } else {
            walk.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 1.5F, 2.5F);
        }
        idleWater.apply(state.swimIdleAnimationState, state.ageInTicks);
        if (state.songTime >= 0.0F) {
            animateSong(state.songTime);
        } else {
            croak.apply(state.croakAnimationState, state.ageInTicks);
            croakingBody.visible = state.croakAnimationState.isStarted();
        }

        if (state.mouthOpen) head.xRot -= 0.6F;

        tongue.visible = state.tongueOut;
        tongueTip.visible = state.tongueOut;
        if (state.tongueOut) {
            tongue.xRot = state.tongueXRot;
            tongue.yRot = state.tongueYRot;
            tongue.zScale = state.tongueLength;

            float pixels = state.tongueLength * 16.0F;
            float flat = Mth.cos(state.tongueXRot);
            tongueTip.x = tongue.x - flat * Mth.sin(state.tongueYRot) * pixels;
            tongueTip.y = tongue.y + Mth.sin(state.tongueXRot) * pixels;
            tongueTip.z = tongue.z - flat * Mth.cos(state.tongueYRot) * pixels;
            tongueTip.xRot = state.tongueXRot;
            tongueTip.yRot = state.tongueYRot;
        }
    }
}