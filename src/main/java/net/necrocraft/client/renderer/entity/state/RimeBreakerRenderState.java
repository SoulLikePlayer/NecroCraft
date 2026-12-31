package net.necrocraft.client.renderer.entity.state;

import net.minecraft.client.renderer.entity.state.RavagerRenderState;

public class RimeBreakerRenderState extends RavagerRenderState {
    public static final int ROAR = 1;
    public static final int CHARGE = 2;
    public static final int STUNNED = 3;

    public int phase;
    public float phaseTime;
}
