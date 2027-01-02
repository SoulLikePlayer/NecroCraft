package net.necrocraft.event;

import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.skeleton.Stray;
import net.minecraft.world.level.levelgen.Heightmap;
import net.necrocraft.core.NecroCraft;
import net.necrocraft.world.entity.ModEntity;
import net.necrocraft.world.entity.monster.phantom.Mirage;
import net.necrocraft.world.entity.monster.skeleton.Echoing;
import net.necrocraft.world.entity.monster.skeleton.Huntsman;
import net.necrocraft.world.entity.monster.skeleton.RimeBreaker;
import net.necrocraft.world.entity.monster.zombie.CarrionToad;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

@EventBusSubscriber(modid = NecroCraft.MODID)
public class ModSpawnEvent {
    @SubscribeEvent
    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                ModEntity.ECHOING.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Echoing::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR
        );

        event.register(
                ModEntity.SHRIEKER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Echoing::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR
        );

        event.register(
                ModEntity.MIRAGE.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mirage::checkMirageSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.OR
        );

        event.register(
                ModEntity.HUNTSMAN.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Huntsman::checkHuntsmanSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );

        event.register(ModEntity.RIMEBREAKER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                RimeBreaker::checkRimeBreakerSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);

        event.register(ModEntity.CARRION_TOAD.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                CarrionToad::checkCarrionToadSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}