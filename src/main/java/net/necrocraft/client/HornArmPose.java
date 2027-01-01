package net.necrocraft.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

public final class HornArmPose {

    public static final EnumProxy<HumanoidModel.ArmPose> PARAMS = new EnumProxy<>(
            HumanoidModel.ArmPose.class,
            true,
            true,
            (IArmPoseTransformer) HornArmPose::apply
    );

    private static void apply(HumanoidModel<?> model, HumanoidRenderState state, HumanoidArm arm) {
        boolean right = arm == HumanoidArm.RIGHT;
        float side = right ? 1.0F : -1.0F;
        var main = right ? model.rightArm : model.leftArm;
        var support = right ? model.leftArm : model.rightArm;

        main.xRot = -1.3491F;
        main.yRot = -0.4947F * side;
        main.zRot = 0.0F;

        support.xRot = -1.1543F;
        support.yRot = 0.4522F * side;
        support.zRot = 0.0F;

        model.head.xRot = 0.08F + Mth.sin(state.ageInTicks * 0.5F) * 0.025F;
        model.head.yRot = 0.0F;
    }
}
