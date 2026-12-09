package net.necrocraft.client.renderer.entity;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.necrocraft.client.model.minion.zombie.ShriekerMinionModel;
import net.necrocraft.client.model.monster.zombie.ShriekerModel;
import net.necrocraft.client.renderer.entity.state.ShriekerRenderState;
import net.necrocraft.client.renderer.entity.state.ZombieMinionRenderState;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.minion.impl.ShriekerMinion;
import net.necrocraft.world.entity.monster.zombie.Shrieker;
import org.jetbrains.annotations.NotNull;

public class ShriekerMinionRenderer extends AbstractZombieMinionRenderer<@NotNull ShriekerMinion, @NotNull ZombieMinionRenderState, @NotNull ShriekerMinionModel<@NotNull ZombieMinionRenderState>> {
    private final static Identifier SHRIEKER_TEXTURE_LOCATION = Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/shrieker/shrieker_minion.png");

    public ShriekerMinionRenderer(EntityRendererProvider.Context context) {
        this(context, ShriekerModel.LAYER, ModelLayers.ZOMBIE_ARMOR);
    }

    public ShriekerMinionRenderer(EntityRendererProvider.Context context, ModelLayerLocation body, ArmorModelSet<ModelLayerLocation> armorSet) {
        super(context,
                new ShriekerMinionModel<>(context.bakeLayer(body)),
                ArmorModelSet.bake(armorSet, context.getModelSet(), ShriekerMinionModel::new));
    }

    @Override
    public Identifier getTextureLocation(ZombieMinionRenderState state) {
        return SHRIEKER_TEXTURE_LOCATION;
    }

    @Override
    public ZombieMinionRenderState createRenderState() {
        return new ZombieMinionRenderState();
    }
}