package net.necrocraft.client.renderer.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.client.model.monster.zombie.CarrionToadModel;
import net.necrocraft.client.renderer.entity.state.CarrionToadRenderState;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.monster.zombie.CarrionToad;
import org.jetbrains.annotations.NotNull;

public class CarrionToadRenderer extends MobRenderer<CarrionToad, CarrionToadRenderState, CarrionToadModel> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/carrion_toad/carrion_toad.png");
    private static final Identifier TEXTURE_EYES_CLOSED =
            Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/carrion_toad/carrion_toad_eyes_closed.png");

    public CarrionToadRenderer(EntityRendererProvider.Context context) {
        super(context, new CarrionToadModel(context.bakeLayer(CarrionToadModel.LAYER)), 0.3F);
    }

    @Override
    public @NotNull CarrionToadRenderState createRenderState() {
        return new CarrionToadRenderState();
    }

    @Override
    public void extractRenderState(@NotNull CarrionToad toad, @NotNull CarrionToadRenderState state, float partialTick) {
        super.extractRenderState(toad, state, partialTick);
        state.croakAnimationState.copyFrom(toad.croakAnimationState);
        state.swimIdleAnimationState.copyFrom(toad.swimIdleAnimationState);

        state.songTime = toad.getSongTime(partialTick);
        state.eatTime = toad.getEatTime(partialTick);
        state.eatingMushroom = toad.isEatingMushroom();
        state.sleepBlend = toad.getSleepBlend(partialTick);
        state.satiety = toad.getSatiety();
        state.eyesClosed = state.sleepBlend > 0.5F || (state.songTime >= 0.25F && state.songTime < 6.15F);

        int phase = toad.getTongueState();
        Entity victim = toad.level().getEntity(toad.getTongueTargetId());
        state.mouthOpen = victim != null && phase != CarrionToad.IDLE;
        state.tongueOut = state.mouthOpen && phase != CarrionToad.WINDUP;
        if (!state.tongueOut) return;

        float yaw = state.bodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 left = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
        Vec3 mouth = toad.getPosition(partialTick)
                .add(forward.scale(3 / 16.0))
                .add(0, 1.501 - 20 / 16.0, 0);
        Vec3 delta = victim.getPosition(partialTick).add(0, victim.getBbHeight() * 0.5, 0).subtract(mouth);

        float full = (float) delta.length();
        float age = toad.getClientTongueAge(partialTick);
        state.tongueLength = switch (phase) {
            case CarrionToad.EXTEND -> Math.min(full, age * CarrionToad.TONGUE_SPEED);
            case CarrionToad.RETRACT -> full * Math.max(0.0F, 1.0F - age / CarrionToad.RETRACT_TICKS);
            default -> full;
        };
        if (state.tongueLength < 0.01F) {
            state.tongueOut = false;
            return;
        }
        Vec3 dir = delta.normalize();

        float mx = (float) dir.dot(left);
        float my = (float) -dir.y;
        float mz = (float) -dir.dot(forward);
        state.tongueXRot = (float) Math.asin(Math.clamp(my, -1.0F, 1.0F));
        state.tongueYRot = (float) Math.atan2(-mx, -mz);
    }

    @Override
    public @NotNull Identifier getTextureLocation(@NotNull CarrionToadRenderState state) {
        return state.eyesClosed ? TEXTURE_EYES_CLOSED : TEXTURE;
    }
}