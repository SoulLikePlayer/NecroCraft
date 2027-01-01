package net.necrocraft.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

public class HornArmPose {

    public static final EnumProxy<HumanoidModel.ArmPose> PARAMS = new EnumProxy<>(
            HumanoidModel.ArmPose.class,
            true,
            true,
            (IArmPoseTransformer) HornArmPose::apply);

    private static void apply(HumanoidModel<?> model, HumanoidRenderState state, HumanoidArm arm) {
        float pitch = Mth.clamp(model.head.xRot, -1.2F, 1.2F) - 1.48F;
        model.rightArm.xRot = pitch;
        model.leftArm.xRot = pitch;
        model.rightArm.yRot = model.head.yRot - 0.55F;
        model.leftArm.yRot = model.head.yRot + 0.55F;
    }
}