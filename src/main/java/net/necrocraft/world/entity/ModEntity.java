package net.necrocraft.world.entity;

import ca.weblite.objc.Proxy;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.minion.impl.*;
import net.necrocraft.world.entity.minion.impl.bogged.RottenMinion;
import net.necrocraft.world.entity.minion.impl.bogged.BoggedMinion;
import net.necrocraft.world.entity.minion.impl.drowned.AbyssalDrownedMinion;
import net.necrocraft.world.entity.minion.impl.drowned.DrownedMinion;
import net.necrocraft.world.entity.minion.impl.echoing.EchoingMinion;
import net.necrocraft.world.entity.minion.impl.huntsman.HuntsmanMinion;
import net.necrocraft.world.entity.minion.impl.husk.AridifiedMinion;
import net.necrocraft.world.entity.minion.impl.husk.HuskMinion;
import net.necrocraft.world.entity.minion.impl.husk.IgnitedMinion;
import net.necrocraft.world.entity.minion.impl.parched.DuneMinion;
import net.necrocraft.world.entity.minion.impl.parched.ParchedMinion;
import net.necrocraft.world.entity.minion.impl.shrieker.ShriekerMinion;
import net.necrocraft.world.entity.minion.impl.stray.FrostyMinion;
import net.necrocraft.world.entity.minion.impl.stray.StrayMinion;
import net.necrocraft.world.entity.monster.phantom.Mirage;
import net.necrocraft.world.entity.monster.skeleton.Echoing;
import net.necrocraft.world.entity.monster.skeleton.Huntsman;
import net.necrocraft.world.entity.monster.skeleton.SkeletonWolf;
import net.necrocraft.world.entity.monster.zombie.Shrieker;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * Central registry of the mod's custom {@link EntityType}s.
 * <p>
 * Entity types are declared as {@link DeferredRegister} entries so they are
 * registered lazily once the underlying registry is available, as required
 * by NeoForge's mod loading lifecycle.
 */
public class  ModEntity {

    /** Deferred register holding all entity types contributed by this mod. */
    public static final DeferredRegister.Entities ENTITY_TYPES =
            DeferredRegister.createEntities(NecroCraft.MODID);

    /** The {@link EntityType} for {@link ZombieMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull ZombieMinion>> ZOMBIE_MINION = ENTITY_TYPES.registerEntityType(
            "zombie_minions",
            ZombieMinion::new,
            MobCategory.MISC
    );

    /** The {@link EntityType} for {@link SkeletonMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull SkeletonMinion>> SKELETON_MINION = ENTITY_TYPES.registerEntityType(
            "skeleton_minions",
            SkeletonMinion::new,
            MobCategory.MISC
    );

    /** The {@link EntityType} for {@link BoggedMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull BoggedMinion>> BOGGED_MINION = ENTITY_TYPES.registerEntityType(
            "bogged_minions",
            BoggedMinion::new,
            MobCategory.MISC
    );

    public static final Supplier<EntityType<@NotNull RottenMinion>> ROTTEN_MINION = ENTITY_TYPES.registerEntityType(
            "rotten_minions",
            RottenMinion::new,
            MobCategory.MISC
    );

    /** The {@link EntityType} for {@link DrownedMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull DrownedMinion>> DROWNED_MINION = ENTITY_TYPES.registerEntityType(
            "drowned_minions",
            DrownedMinion::new,
            MobCategory.MISC
    );

    public static final Supplier<EntityType<@NotNull AbyssalDrownedMinion>> ABYSSAL_DROWNED_MINION = ENTITY_TYPES.registerEntityType(
            "abyssal_drowned_minions",
            AbyssalDrownedMinion::new,
            MobCategory.MISC
    );

    /** The {@link EntityType} for {@link HuskMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull HuskMinion>> HUSK_MINION = ENTITY_TYPES.registerEntityType(
            "husk_minions",
            HuskMinion::new,
            MobCategory.MISC
    );

    public static final Supplier<EntityType<@NotNull AridifiedMinion>> ARIDIFIED_MINION = ENTITY_TYPES.registerEntityType(
            "aridified_minions",
            AridifiedMinion::new,
            MobCategory.MISC
    );

    public static final Supplier<EntityType<@NotNull IgnitedMinion>> IGNITED_MINION = ENTITY_TYPES.registerEntityType(
            "ignited_minions",
            IgnitedMinion::new,
            MobCategory.MISC
    );

    /** The {@link EntityType} for {@link ParchedMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull ParchedMinion>> PARCHED_MINION = ENTITY_TYPES.registerEntityType(
            "parched_minions",
            ParchedMinion::new,
            MobCategory.MISC
    );

    public static final Supplier<EntityType<@NotNull DuneMinion>> DUNE_MINION = ENTITY_TYPES.registerEntityType(
            "dune_minions",
            DuneMinion::new,
            MobCategory.MISC
    );

    /** The {@link EntityType} for {@link StrayMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull StrayMinion>> STRAY_MINION = ENTITY_TYPES.registerEntityType(
            "stray_minions",
            StrayMinion::new,
            MobCategory.MISC
    );

    public static final Supplier<EntityType<@NotNull FrostyMinion>> FROSTY_MINION = ENTITY_TYPES.registerEntityType(
            "frosty_minions",
            FrostyMinion::new,
            MobCategory.MISC
    );

    public static final Supplier<EntityType<@NotNull EchoingMinion>> ECHOING_MINION = ENTITY_TYPES.registerEntityType(
            "echoing_minions",
            EchoingMinion::new,
            MobCategory.MISC
    );

    public static final Supplier<EntityType<@NotNull ShriekerMinion>> SHRIEKER_MINION = ENTITY_TYPES.registerEntityType(
            "shrieker_minions",
            ShriekerMinion::new,
            MobCategory.MISC
    );

    public static final Supplier<EntityType<@NotNull HuntsmanMinion>> HUNTSMAN_MINION = ENTITY_TYPES.registerEntityType(
            "huntsman_minions",
            HuntsmanMinion::new,
            MobCategory.MISC
    );

    public static final Supplier<EntityType<@NotNull Echoing>> ECHOING = ENTITY_TYPES.registerEntityType(
            "echoing",
            Echoing::new,
            MobCategory.MONSTER
    );

    public static final Supplier<EntityType<@NotNull Huntsman>> HUNTSMAN = ENTITY_TYPES.registerEntityType(
            "huntsman",
            Huntsman::new,
            MobCategory.MONSTER,
            builder -> builder
                    .sized(0.6F, 1.99F)
                    .eyeHeight(1.74F)
                    .ridingOffset(-0.7F)

    );

    public static final Supplier<EntityType<@NotNull Shrieker>> SHRIEKER = ENTITY_TYPES.registerEntityType(
            "shrieker",
            Shrieker::new,
            MobCategory.MONSTER
    );

    public static final Supplier<EntityType<@NotNull Mirage>> MIRAGE = ENTITY_TYPES.registerEntityType(
            "mirage",
            Mirage::new,
            MobCategory.MONSTER
    );

    public static final Supplier<EntityType<@NotNull SkeletonWolf>> SKELETON_WOLF = ENTITY_TYPES.registerEntityType(
        "skeleton_wolf",
        SkeletonWolf::new,
        MobCategory.MONSTER,
            builder -> builder
                    .sized(0.6F, 0.85F)
                    .eyeHeight(0.68F)

    );
}