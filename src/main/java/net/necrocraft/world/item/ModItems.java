package net.necrocraft.world.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.InstrumentComponent;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.ModEntity;
import net.necrocraft.world.food.ModFoods;
import net.necrocraft.world.item.bonus.AbstractBonusItem;
import net.necrocraft.world.item.bonus.impl.*;
import net.necrocraft.world.item.bonus.impl.alchemist.AlchemistAdvancedBonusItem;
import net.necrocraft.world.item.bonus.impl.alchemist.AlchemistBonusItem;
import net.necrocraft.world.item.bonus.impl.alchemist.AlchemistBrainBonusItem;
import net.necrocraft.world.item.bonus.impl.alchemist.AlchemistDeathBonusItem;
import net.necrocraft.world.item.bonus.impl.farmer.*;
import net.necrocraft.world.item.bonus.impl.synced.*;
import net.necrocraft.world.item.book.NecronomiconItem;
import net.necrocraft.world.item.book.NecronomiconVolume;
import net.necrocraft.world.item.component.ModConsumables;
import net.necrocraft.world.item.equipment.NemesisShard;
import net.necrocraft.world.item.equipment.RimeBreakerTuskItem;
import net.necrocraft.world.item.equipment.bone.classic.BoneAxe;
import net.necrocraft.world.item.equipment.bone.classic.BoneEquipment;
import net.necrocraft.world.item.equipment.ObedienceScepter;
import net.necrocraft.world.item.equipment.SoulTotem;
import net.necrocraft.world.item.equipment.bone.classic.BoneHoe;
import net.necrocraft.world.item.equipment.bone.classic.BoneShovel;
import net.necrocraft.world.item.equipment.bone.netherified.NetherifiedBoneAxe;
import net.necrocraft.world.item.equipment.bone.netherified.NetherifiedBoneEquipment;
import net.necrocraft.world.item.equipment.bone.netherified.NetherifiedBoneHoe;
import net.necrocraft.world.item.equipment.bone.netherified.NetherifiedBoneShovel;
import net.necrocraft.world.item.equipment.bow.IceBowItem;
import net.necrocraft.world.item.equipment.bow.PoisonnedBowItem;
import net.necrocraft.world.item.equipment.bow.SandBowItem;
import net.necrocraft.world.item.equipment.bow.SculkBowItem;
import net.necrocraft.world.level.block.ModBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;
import java.util.function.UnaryOperator;

public class ModItems{
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(NecroCraft.MODID);

    private static DeferredItem<@NotNull Item> register(String name, Function<Item.Properties, Item> factory) {
        return ITEMS.registerItem(name, factory, UnaryOperator.identity());
    }

    private static DeferredItem<@NotNull Item> register(
            String name, Function<Item.Properties, Item> factory, UnaryOperator<Item.Properties> props) {
        return ITEMS.registerItem(name, factory, props);
    }

    private static <T extends AbstractBonusItem> DeferredItem<@NotNull T> registerBonus(
            String name, Function<Item.Properties, T> factory) {
        return ITEMS.registerItem(name, factory, UnaryOperator.identity());
    }

    private static <T extends AbstractBonusItem> DeferredItem<@NotNull T> registerBonus(
            String name, Function<Item.Properties, T> factory, Rarity rarity) {
        return ITEMS.registerItem(name, factory, p -> p.rarity(rarity));
    }

    private static <T extends AbstractBonusItem> DeferredItem<@NotNull T> registerBonus(
            String name, Function<Item.Properties, T> factory, UnaryOperator<Item.Properties> props) {
        return ITEMS.registerItem(name, factory, props);
    }

    public static final DeferredItem<@NotNull Item> NECROTIC_SHARD =
            register("necrotic_shard", Item::new);

    public static final DeferredItem<@NotNull Item> NECROTIC_POWDER =
            register("necrotic_powder", Item::new);

    public static final DeferredItem<@NotNull Item> PHYLACTERY_SHARD =
            register("phylactery_shard", Item::new);

    public static final DeferredItem<@NotNull Item> PHYLACTERY_POWDER =
            register("phylactery_powder", Item::new);

    public static final DeferredItem<@NotNull Item> HUNTER_MARK =
            register("hunter_mark", Item::new, properties -> properties
                    .stacksTo(16));

    public static final DeferredItem<@NotNull Item> RIME_TUSK_SHARD =
            register("rime_tusk_shard", Item::new, properties -> properties
                    .stacksTo(16));

    public static final DeferredItem<@NotNull Item> CARRION_BEZOAR =
            register("carrion_bezoar", Item::new, properties -> properties
                    .stacksTo(16));

    public static final DeferredItem<@NotNull Item> SCARLET_CARRION_BEZOAR =
            register("scarlet_carrion_bezoar", Item::new, properties -> properties
                    .stacksTo(16));

    public static final DeferredItem<@NotNull Item> BROWN_CARRION_BEZOAR =
            register("brown_carrion_bezoar", Item::new, properties -> properties
                    .stacksTo(16));

    public static final DeferredItem<@NotNull Item> BRAIN =
            register("brain", Item::new);

    public static final DeferredItem<@NotNull Item> NEMESIS_SHARD =
            register("nemesis_shard", NemesisShard::new);

    public static final DeferredItem<@NotNull Item> SOUL_TOTEM =
            register("soul_totem", SoulTotem::new);

    public static final DeferredItem<@NotNull Item> OBEDIENCE_SCEPTER =
            register("obedience_scepter", ObedienceScepter::new);

    public static final DeferredItem<@NotNull Item> NECROTIC_APPLE = register(
            "necrotic_apple",
            Item::new,
            properties -> properties.food(ModFoods.NECROTIC_APPLE, ModConsumables.NECROTIC_APPLE)
    );

    public static final DeferredItem<@NotNull AbstractBonusItem> SCULKED_ROTTEN_FLESH = registerBonus(
            "sculked_rotten_flesh",
            SculkRottenFlesh::new,
            properties -> properties.food(ModFoods.SCULKED_ROTTEN_FLESH, ModConsumables.SCULKED_ROTTEN_FLESH)
    );

    public static final DeferredItem<@NotNull AbstractBonusItem> SCULKED_RADAR_BONUS_ITEM = registerBonus(
            "sculked_radar_bonus_item",
            SculkedRadarBonusItem::new
    );

    public static final DeferredItem<@NotNull Item> BONE_SWORD = register(
            "bone_sword",
            BoneEquipment::new,
            properties -> properties.sword(ModToolMaterial.BONE, 3.0F, -2.4F)
    );

    public static final DeferredItem<@NotNull Item> BONE_SHOVEL = register(
            "bone_shovel",
            BoneShovel::new,
            properties -> properties.shovel(ModToolMaterial.BONE, 1.5f, -3.0f)
    );

    public static final DeferredItem<@NotNull Item> BONE_PICKAXE = register(
            "bone_pickaxe",
            BoneEquipment::new,
            properties -> properties.pickaxe(ModToolMaterial.BONE, 1.0f, -2.8f)
    );

    public static final DeferredItem<@NotNull Item> BONE_AXE = register(
            "bone_axe",
            BoneAxe::new,
            properties -> properties.axe(ModToolMaterial.BONE, 7.0f, -3.2f)
    );

    public static final DeferredItem<@NotNull Item> BONE_HOE = register(
            "bone_hoe",
            BoneHoe::new,
            properties -> properties.hoe(ModToolMaterial.BONE, -2.0f, -3.2f)
    );

    public static final DeferredItem<@NotNull Item> NETHERIFIED_BONE_SWORD = register(
            "netherified_bone_sword",
            NetherifiedBoneEquipment::new,
            properties -> properties
                    .sword(ModToolMaterial.NETHERIFIED_BONE, 3.0F, -2.4F)
                    .fireResistant()
    );

    public static final DeferredItem<@NotNull Item> NETHERIFIED_BONE_SHOVEL = register(
            "netherified_bone_shovel",
            NetherifiedBoneShovel::new,
            properties -> properties
                    .shovel(ModToolMaterial.NETHERIFIED_BONE, 1.5f, -3.0f)
                    .fireResistant()
    );

    public static final DeferredItem<@NotNull Item> NETHERIFIED_BONE_PICKAXE = register(
            "netherified_bone_pickaxe",
            NetherifiedBoneEquipment::new,
            properties -> properties
                    .pickaxe(ModToolMaterial.NETHERIFIED_BONE, 1.0f, -2.8f)
                    .fireResistant()
    );

    public static final DeferredItem<@NotNull Item> NETHERIFIED_BONE_AXE = register(
            "netherified_bone_axe",
            NetherifiedBoneAxe::new,
            properties -> properties
                    .axe(ModToolMaterial.NETHERIFIED_BONE, -2.0f, -3.2f)
                    .fireResistant()
    );

    public static final DeferredItem<@NotNull Item> NETHERIFIED_BONE_HOE = register(
            "netherified_bone_hoe",
            NetherifiedBoneHoe::new,
            properties -> properties
                    .hoe(ModToolMaterial.NETHERIFIED_BONE, 7.0f, -3.2f)
                    .fireResistant()
    );

    public static final DeferredItem<@NotNull Item> RIMEBREAKER_TUSK =
            register("rimebreaker_tusk", RimeBreakerTuskItem::new, properties -> properties
                    .stacksTo(1)
                    .delayedComponent(DataComponents.INSTRUMENT, context ->
                            new InstrumentComponent(context.getOrThrow(ModInstruments.RIMEBREAKER_TUSK))));

    public static final DeferredItem<@NotNull Item> SAND_BOW_ITEM = register(
            "sand_bow_item",
            SandBowItem::new,
            properties -> properties
                    .durability(384)
                    .enchantable(1)
    );

    public static final DeferredItem<@NotNull Item> ICE_BOW_ITEM = register(
            "ice_bow_item",
            IceBowItem::new,
            properties -> properties
                    .durability(384)
                    .enchantable(1)
    );

    public static final DeferredItem<@NotNull Item> POISONNED_BOW_ITEM = register(
            "poisonned_bow_item",
            PoisonnedBowItem::new,
            properties -> properties
                    .durability(384)
                    .enchantable(1)
    );

    public final static DeferredItem<@NotNull Item> SCULK_BOW_ITEM = register(
            "sculk_bow_item",
            SculkBowItem::new,
            properties -> properties
                    .durability(384)
                    .enchantable(1)
    );

    public static final DeferredItem<@NotNull Item> ECHOING_SPAWN_EGG = register(
            "echoing_spawn_egg",
            SpawnEggItem::new,
            properties -> properties
                    .spawnEgg(ModEntity.ECHOING.get())
    );

    public static final DeferredItem<@NotNull Item> SHRIEKER_SPAWN_EGG = register(
            "shrieker_spawn_egg",
            SpawnEggItem::new,
            properties -> properties
                    .spawnEgg(ModEntity.SHRIEKER.get())
    );

    public static final DeferredItem<@NotNull Item> MIRAGE_SPAWN_EGG = register(
            "mirage_spawn_egg",
            SpawnEggItem::new,
            properties -> properties
                    .spawnEgg(ModEntity.MIRAGE.get())
    );

    public static final DeferredItem<@NotNull Item> HUNTSMAN_SPAWN_EGG = register(
            "huntsman_spawn_egg",
            SpawnEggItem::new,
            properties -> properties
                    .spawnEgg(ModEntity.HUNTSMAN.get())
    );

    public static final DeferredItem<@NotNull Item> SKELETON_WOLF_SPAWN_EGG = register(
            "skeleton_wolf_spawn_egg",
            SpawnEggItem::new,
            properties -> properties
                    .spawnEgg(ModEntity.SKELETON_WOLF.get())
    );

    public static final DeferredItem<@NotNull Item> RIMEBREAKER_SPAWN_EGG = register(
            "rimebreaker_spawn_egg",
            SpawnEggItem::new,
            properties -> properties
                    .spawnEgg(ModEntity.RIMEBREAKER.get())
    );

    public static final DeferredItem<@NotNull Item> CARRION_TOAD_SPAWN_EGG = register(
            "carrion_toad_spawn_egg",
            SpawnEggItem::new,
            properties -> properties
                    .spawnEgg(ModEntity.CARRION_TOAD.get())
    );

    public static final DeferredItem<@NotNull AbstractBonusItem> SOLID_SKIN_BONUS_ITEM =
            registerBonus("solid_skin_bonus_item", SolidSkinBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> POST_MORTEM_EXPLOSION_BONUS_ITEM =
            registerBonus("post_mortem_explosion_bonus_item", PostMortemExplosionBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> STORAGE_BONUS_ITEM =
            registerBonus("storage_bonus_item", StorageBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> HUNTER_BONUS_ITEM =
            registerBonus("hunter_bonus_item", HunterBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> SLAYER_BONUS_ITEM =
            registerBonus("slayer_bonus_item", SlayerBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> FARMER_BONUS_ITEM =
            registerBonus("farmer_bonus_item", FarmerBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> AUTO_PLANTER_BONUS_ITEM =
            registerBonus("auto_planter_bonus_item", AutoPlanterBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> AUTO_TILLER_BONUS_ITEM =
            registerBonus("auto_tiller_bonus_item", AutoTillerBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> SOUL_GENERATOR_BONUS_ITEM =
            registerBonus("soul_generator_bonus_item", SoulGenerationBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> CYCLE_OF_NEMESIS_BONUS_ITEM =
            registerBonus("cycle_nemesis_bonus_item", CycleOfNemesisBonusItem::new, Rarity.RARE);

    public static final DeferredItem<@NotNull AbstractBonusItem> MUMMY_WRAPPING_BONUS_ITEM =
            registerBonus("mummy_wrapping_bonus_item", MummyWrappingBonusItem::new, Rarity.UNCOMMON);

    public static final DeferredItem<@NotNull AbstractBonusItem> TRIDENT_SHARD_BONUS_ITEM =
            registerBonus("trident_shard_bonus_item", TridentShardBonusItem::new, Rarity.UNCOMMON);

    public static final DeferredItem<@NotNull AbstractBonusItem> ZOMBIE_NAUTILUS_SHELL_BONUS_ITEM =
            registerBonus("zombie_nautilus_shell", ZombieNautillusShellBonusItem::new, Rarity.UNCOMMON);

    public static final DeferredItem<@NotNull AbstractBonusItem> STRAY_CAPE_BONUS_ITEM =
            registerBonus("stray_cape_bonus_item", StrayCapeBonusItem::new, Rarity.UNCOMMON);

    public static final DeferredItem<@NotNull AbstractBonusItem> FROSTY_BONE_BONUS_ITEM =
            registerBonus("frosty_bone_bonus_item", FrostyBoneBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> CRACKED_HUSK_JAW_BONUS_ITEM =
            registerBonus("cracked_husk_jaw_bonus_item", CrackedHuskJawBonusItem::new, Rarity.UNCOMMON);

    public static final DeferredItem<@NotNull AbstractBonusItem> POISONED_BONE_BONUS_ITEM = registerBonus(
            "poisoned_bone_bonus_item",
            PoisonedBoneBonusItem::new,
            properties -> properties
    );

    public static final DeferredItem<@NotNull AbstractBonusItem> ECHOING_BONE_BONUS_ITEM = registerBonus(
            "echoing_bone_bonus_item",
            EchoingBoneBonusItem::new,
            properties -> properties
    );

    public static final DeferredItem<@NotNull AbstractBonusItem> WITHERED_BONE_BONUS_ITEM = registerBonus(
            "withered_bone_bonus_item",
            WitheredBoneBonusItem::new,
            properties -> properties
    );

    public static final DeferredItem<@NotNull AbstractBonusItem> DEHYDRATED_ROTTEN_FLESH_BONUS_ITEM = registerBonus(
            "dehydrated_rotten_flesh_bonus_item",
            DehydratedRottenFleshBonusItem::new,
            properties -> properties
                    .rarity(Rarity.UNCOMMON)
                    .food(ModFoods.DEHYDRATED_ROTTEN_FLESH, ModConsumables.DEHYDRATED_ROTTEN_FLESH)
    );

    public static final DeferredItem<@NotNull AbstractBonusItem> PARCHED_BONE_BONUS_ITEM = registerBonus(
            "parched_bone_bonus_item",
            ParchedBoneBonusItem::new,
            properties -> properties
    );

    public static final DeferredItem<@NotNull AbstractBonusItem> MIRAGE_MEMBRANE_BONUS_ITEM = registerBonus(
            "mirage_membrane_bonus_item",
            MirageMembraneBonusItem::new
    );

    public static final DeferredItem<@NotNull AbstractBonusItem> NETHERIFIED_BONE_BONUS_ITEM = registerBonus(
            "netherified_bone_bonus_item",
            NetherifiedBoneBonusItem::new,
            properties -> properties
                    .rarity(Rarity.UNCOMMON)
                    .fireResistant()
    );

    public static final DeferredItem<@NotNull Item> NECRONOMICON_1 = register(
            "necronomicon_volume_1",
            props -> new NecronomiconItem(NecronomiconVolume.VOLUME_1, props.stacksTo(1))
    );

    public static final DeferredItem<@NotNull AbstractBonusItem> TRIAL_VAULT_BONUS_ITEM =
            registerBonus("trial_vault_bonus_item", TrialVaultBonusItem::new, Rarity.RARE);

    public static final DeferredItem<@NotNull AbstractBonusItem> ALCHEMIST_BONUS_ITEM =
            registerBonus("alchemist_bonus_item", AlchemistBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> ALCHEMIST_BRAIN_BONUS_ITEM =
            registerBonus("alchemist_brain_bonus_item", AlchemistBrainBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> ALCHEMIST_ADVANCED_BONUS_ITEM =
            registerBonus("alchemist_advanced_bonus_item", AlchemistAdvancedBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> SEED_SCAVENGER_BONUS_ITEM =
            registerBonus("seed_scavenger_bonus_item", SeedScavengerBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> AUTO_FERTILIZE_BONUS_ITEM =
            registerBonus("auto_fertilize_bonus_item", AutoFertilizeBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> YIELD_BONUS_ITEM =
            registerBonus("yield_bonus_item", YieldBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> NETHER_WART_FARMER_BONUS_ITEM =
            registerBonus("nether_wart_farmer_bonus_item", NetherWartFarmerBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> FARMER_ADVANCED_BONUS_ITEM =
            registerBonus("farmer_advanced_bonus_item", FarmerAdvancedBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> ALCHEMIST_DEATH_BONUS_ITEM =
            registerBonus("alchemist_death_bonus_item", AlchemistDeathBonusItem::new);

    public static final DeferredItem<@NotNull AbstractBonusItem> SKELETON_WOLF_INVOCATION_BONUS_ITEM =
            registerBonus("skeleton_wolf_invocation_bonus_item", SkeletonWolfInvocationBonusItem::new);

    public static final DeferredItem<@NotNull BlockItem> SOUL_CARVING_TABLE =
            ITEMS.registerSimpleBlockItem(ModBlock.SOUL_CARVING_TABLE_BLOCK);

    public static final DeferredItem<@NotNull BlockItem> PEDESTAL_BLOCK =
            ITEMS.registerSimpleBlockItem(ModBlock.PEDESTAL_BLOCK);

    public static final DeferredItem<@NotNull BlockItem> ALTAR_BLOCK =
            ITEMS.registerSimpleBlockItem(ModBlock.RITUAL_ALTAR_BLOCK);
}