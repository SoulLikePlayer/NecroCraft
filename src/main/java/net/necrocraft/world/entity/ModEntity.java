package net.necrocraft.world.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.Vec3;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.minion.AbstractMinion;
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
import net.necrocraft.world.entity.monster.skeleton.RimeBreaker;
import net.necrocraft.world.entity.monster.skeleton.SkeletonWolf;
import net.necrocraft.world.entity.monster.zombie.CarrionToad;
import net.necrocraft.world.entity.monster.zombie.Shrieker;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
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

    private static final Map<String, Supplier<? extends EntityType<? extends AbstractMinion>>> MINIONS =
            new LinkedHashMap<>();

    /** Read-only view: command name -> minion entity type. */
    public static Map<String, Supplier<? extends EntityType<? extends AbstractMinion>>> minions() {
        return Collections.unmodifiableMap(MINIONS);
    }

    private static <T extends AbstractMinion> Supplier<EntityType<@NotNull T>> registerMinion(
            String name, EntityType.EntityFactory<T> factory) {
        Supplier<EntityType<@NotNull T>> type =
                ENTITY_TYPES.registerEntityType(name + "_minions", factory, MobCategory.MISC);
        MINIONS.put(name, type);
        return type;
    }

    /** The {@link EntityType} for {@link ZombieMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull ZombieMinion>> ZOMBIE_MINION = registerMinion("zombie", ZombieMinion::new);

    /** The {@link EntityType} for {@link SkeletonMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull SkeletonMinion>> SKELETON_MINION = registerMinion("skeleton", SkeletonMinion::new);

    /** The {@link EntityType} for {@link BoggedMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull BoggedMinion>> BOGGED_MINION = registerMinion("bogged", BoggedMinion::new);

    public static final Supplier<EntityType<@NotNull RottenMinion>> ROTTEN_MINION = registerMinion("rotten", RottenMinion::new);

    /** The {@link EntityType} for {@link DrownedMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull DrownedMinion>> DROWNED_MINION = registerMinion("drowned", DrownedMinion::new);

    public static final Supplier<EntityType<@NotNull AbyssalDrownedMinion>> ABYSSAL_DROWNED_MINION = registerMinion("abyssal_drowned", AbyssalDrownedMinion::new);

    /** The {@link EntityType} for {@link HuskMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull HuskMinion>> HUSK_MINION = registerMinion("husk", HuskMinion::new);

    public static final Supplier<EntityType<@NotNull AridifiedMinion>> ARIDIFIED_MINION = registerMinion("aridified", AridifiedMinion::new);

    public static final Supplier<EntityType<@NotNull IgnitedMinion>> IGNITED_MINION = registerMinion("ignited", IgnitedMinion::new);

    /** The {@link EntityType} for {@link ParchedMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull ParchedMinion>> PARCHED_MINION = registerMinion("parched", ParchedMinion::new);

    public static final Supplier<EntityType<@NotNull DuneMinion>> DUNE_MINION = registerMinion("dune", DuneMinion::new);

    /** The {@link EntityType} for {@link StrayMinion}, classified under {@link MobCategory#MISC}. */
    public static final Supplier<EntityType<@NotNull StrayMinion>> STRAY_MINION = registerMinion("stray", StrayMinion::new);

    public static final Supplier<EntityType<@NotNull FrostyMinion>> FROSTY_MINION = registerMinion("frosty", FrostyMinion::new);

    public static final Supplier<EntityType<@NotNull EchoingMinion>> ECHOING_MINION = registerMinion("echoing", EchoingMinion::new);

    public static final Supplier<EntityType<@NotNull ShriekerMinion>> SHRIEKER_MINION = registerMinion("shrieker", ShriekerMinion::new);

    public static final Supplier<EntityType<@NotNull HuntsmanMinion>> HUNTSMAN_MINION = registerMinion("huntsman", HuntsmanMinion::new);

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

    public static final Supplier<EntityType<@NotNull RimeBreaker>> RIMEBREAKER = ENTITY_TYPES.registerEntityType(
            "rimebreaker",
            RimeBreaker::new,
            MobCategory.MONSTER,
            builder -> builder
                    .sized(1.95F, 2.2F)
                    .passengerAttachments(new Vec3(0.0, 2.26, -0.06))
                    .clientTrackingRange(10)
    );

    public static final Supplier<EntityType<@NotNull CarrionToad>> CARRION_TOAD = ENTITY_TYPES.registerEntityType(
            "carrion_toad",
            CarrionToad::new,
            MobCategory.MONSTER,
            builder -> builder
                    .sized(1.3F, 1.1F)
                    .eyeHeight(0.75F)
                    .clientTrackingRange(10)
    );
}