package net.necrocraft.client.renderer.entity.state;

import net.minecraft.client.renderer.entity.state.UndeadRenderState;
import net.necrocraft.world.entity.minion.MinionProfession;

public class AbstractMinionRenderState extends UndeadRenderState {
    public boolean isAggressive;
    public boolean isNemesis;
    public boolean isHoldingBow;

    public MinionProfession profession = MinionProfession.NONE;
}
