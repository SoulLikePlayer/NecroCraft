package net.necrocraft.client.renderer.entity;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.necrocraft.client.model.monster.zombie.ShriekerModel;
import net.necrocraft.client.renderer.entity.state.ShriekerRenderState;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.monster.zombie.Shrieker;
import org.jetbrains.annotations.NotNull;

public class ShriekerRenderer extends AbstractZombieRenderer<@NotNull Shrieker, @NotNull ShriekerRenderState, @NotNull ShriekerModel<@NotNull ShriekerRenderState>> {
    private final static Identifier SHRIEKER_TEXTURE_LOCATION = Identifier.fromNamespaceAndPath(NecroCraft.MODID, "textures/entity/shrieker/shrieker.png");

    public ShriekerRenderer(EntityRendererProvider.Context context) {
        this(context, ShriekerModel.LAYER, ShriekerModel.BABY_LAYER, ModelLayers.ZOMBIE_ARMOR, ModelLayers.ZOMBIE_BABY_ARMOR);
    }

    public ShriekerRenderer(EntityRendererProvider.Context context, ModelLayerLocation body, ModelLayerLocation babyBody, ArmorModelSet<ModelLayerLocation> armorSet, ArmorModelSet<ModelLayerLocation> babyArmorSet) {
        super(context,
                new ShriekerModel<>(context.bakeLayer(body)),
                new ShriekerModel<>(context.bakeLayer(babyBody)),
                ArmorModelSet.bake(armorSet, context.getModelSet(), ShriekerModel::new),
                ArmorModelSet.bake(babyArmorSet, context.getModelSet(), ShriekerModel::new));
    }

    @Override
    public Identifier getTextureLocation(ShriekerRenderState state) {
        return SHRIEKER_TEXTURE_LOCATION;
    }

    @Override
    public ShriekerRenderState createRenderState() {
        return new ShriekerRenderState();
    }
}