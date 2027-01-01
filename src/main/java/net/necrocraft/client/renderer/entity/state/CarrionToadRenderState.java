package net.necrocraft.client.renderer.entity.state;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

public class CarrionToadRenderState extends LivingEntityRenderState {
    public final AnimationState croakAnimationState = new AnimationState();
    public final AnimationState swimIdleAnimationState = new AnimationState();
    public float songTime = -1.0F;
    public boolean eyesClosed;
    public boolean mouthOpen;
    public boolean tongueOut;
    public float eatTime = -1.0F;
    public boolean eatingMushroom;
    public float sleepBlend;
    public int satiety;

    public float tongueLength;
    public float tongueXRot;
    public float tongueYRot;
}