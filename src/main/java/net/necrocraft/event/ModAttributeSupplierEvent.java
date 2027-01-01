package net.necrocraft.event;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.entity.monster.skeleton.Parched;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.skeleton.Stray;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.monster.phantom.Mirage;
import net.necrocraft.world.entity.monster.skeleton.Echoing;
import net.necrocraft.world.entity.monster.skeleton.Huntsman;
import net.necrocraft.world.entity.monster.skeleton.RimeBreaker;
import net.necrocraft.world.entity.monster.skeleton.SkeletonWolf;
import net.necrocraft.world.entity.monster.zombie.CarrionToad;
import net.necrocraft.world.entity.monster.zombie.Shrieker;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

import static net.necrocraft.world.entity.ModEntity.*;

/**
 * Supplies the default {@link net.minecraft.world.entity.ai.attributes.AttributeMap}
 * for the mod's minion entity types.
 * <p>
 * Minions currently reuse the vanilla base attributes of the mob they are
 * derived from ({@link Zombie} and {@link Skeleton}) rather than defining
 * a bespoke attribute set.
 */
@EventBusSubscriber(modid = NecroCraft.MODID)
public class ModAttributeSupplierEvent {

    /**
     * Registers the default attribute suppliers for {@code ZOMBIE_MINION} and
     * {@code SKELETON_MINION}, mirroring vanilla {@link Zombie} and {@link Skeleton} attributes.
     *
     * @param event the NeoForge event used to register attribute suppliers for entity types
     */
    @SubscribeEvent
    public static void createDefaultAttributes(EntityAttributeCreationEvent event){
        event.put(ECHOING.get(), Echoing.createAttributes().build());
        event.put(HUNTSMAN.get(), Huntsman.createAttribute().build());
        event.put(SHRIEKER.get(), Shrieker.createAttributes().build());

        event.put(SKELETON_WOLF.get(), SkeletonWolf.createAttributes().build());

        event.put(ZOMBIE_MINION.get(), Zombie.createAttributes().build());

        event.put(SHRIEKER_MINION.get(), Shrieker.createAttributes().build());

        event.put(SKELETON_MINION.get(), Skeleton.createAttributes().build());

        event.put(HUNTSMAN_MINION.get(), Huntsman.createAttribute().build());

        event.put(ECHOING_MINION.get(), Echoing.createAttributes().build());

        event.put(BOGGED_MINION.get(), Bogged.createAttributes().build());
        event.put(ROTTEN_MINION.get(),
                Bogged.createAttributes()
                        .add(Attributes.ATTACK_DAMAGE, 2.5F)
                        .build());

        event.put(DROWNED_MINION.get(), Drowned.createAttributes().build());
        event.put(ABYSSAL_DROWNED_MINION.get(), Drowned.createAttributes().build());

        event.put(HUSK_MINION.get(), Husk.createAttributes().build());
        event.put(ARIDIFIED_MINION.get(),
                Husk.createAttributes()
                        .add(Attributes.MAX_HEALTH, 10.0F)
                        .add(Attributes.ATTACK_DAMAGE, 2.5F)
                        .add(Attributes.MOVEMENT_SPEED, 0.02F)
                        .build()
        );
        event.put(IGNITED_MINION.get(),
                Husk.createAttributes()
                        .build()
        );

        event.put(PARCHED_MINION.get(),
                Parched.createAttributes()
                        .build()
        );
        event.put(DUNE_MINION.get(),
                Parched.createAttributes()
                        .build()
        );

        event.put(STRAY_MINION.get(), Stray.createAttributes().build());
        event.put(FROSTY_MINION.get(),
                Stray.createAttributes()
                        .add(Attributes.MOVEMENT_SPEED, 0.05F)
                        .build()
        );

        event.put(MIRAGE.get(),
                Mirage.createAttribute()
                        .build()
        );

        event.put(RIMEBREAKER.get(),
                RimeBreaker.createAttributes()
                        .build());

        event.put(CARRION_TOAD.get(),
                CarrionToad.createAttributes()
                        .build());
    }
}