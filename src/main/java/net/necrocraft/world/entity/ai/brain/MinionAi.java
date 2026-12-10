package net.necrocraft.world.entity.ai.brain;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.schedule.Activity;
import net.necrocraft.world.entity.ai.brain.behavior.*;
import net.necrocraft.world.entity.ai.brain.behavior.alchemist.BrewPotionsBehavior;
import net.necrocraft.world.entity.ai.brain.behavior.farmer.*;
import net.necrocraft.world.entity.ai.brain.behavior.hunter.HuntPreyBehavior;
import net.necrocraft.world.entity.minion.AbstractMinion;
import net.necrocraft.world.entity.minion.impl.EchoingMinion;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

public final class MinionAi {
    private static final float FOLLOW_SPEED = 1.0F;
    private static final float FOLLOW_START_DISTANCE = 10.0F;
    private static final float FOLLOW_STOP_DISTANCE = 2.0F;

    private static final double WORK_SPEED = 1.0D;
    private static final int WORK_RADIUS = 6;
    private static final double STORE_SPEED = 1.0D;
    private static final int SEED_SEARCH_RADIUS = 8;

    private static final JobStoragePolicy STORAGE_POLICY = MinionJobs.storagePolicy(WORK_RADIUS);

    private static Brain.@Nullable Provider<@NotNull AbstractMinion> provider;

    private MinionAi() {}

    public static Brain.Provider<@NotNull AbstractMinion> provider() {
        if (provider == null) {
            provider = Brain.provider(
                    List.of(ModSensorTypes.OWNER_COMBAT.get(),
                            ModSensorTypes.HUNT_PREY.get()),
                    MinionAi::activities);
        }
        return provider;
    }

    private static List<ActivityData<@NotNull AbstractMinion>> activities(AbstractMinion minion) {
        return List.of(
                ActivityData.create(
                        Activity.CORE,
                        ImmutableList.of(
                                Pair.of(0, new ClearInvalidTargetBehavior()),
                                Pair.of(1, new NemesisTargetBehavior()),
                                Pair.of(2, new AssistOwnerBehavior()),
                                Pair.of(3, new HuntPreyBehavior()))),
                ActivityData.create(Activity.IDLE, idleBehaviors(minion)));
    }

    private static ImmutableList<@NotNull Pair<Integer, ? extends BehaviorControl<? super AbstractMinion>>> idleBehaviors(AbstractMinion minion) {
        ImmutableList.Builder<@NotNull Pair<Integer, ? extends BehaviorControl<? super AbstractMinion>>> idle = ImmutableList.builder();
        int priority = 0;

        if (minion instanceof EchoingMinion) {
            idle.add(Pair.of(priority++, new InvestigateHeardPositionBehavior()));
        }

        idle.add(Pair.of(priority++, new StoreItemsInContainerBehavior(STORE_SPEED, STORAGE_POLICY)));

        idle.add(Pair.of(priority++, new FarmCropsBehavior(WORK_SPEED, WORK_RADIUS)));
        idle.add(Pair.of(priority++, new FetchSeedsFromChestBehavior(WORK_SPEED, SEED_SEARCH_RADIUS, WORK_RADIUS)));
        idle.add(Pair.of(priority++, new PlantSeedsBehavior(WORK_SPEED, WORK_RADIUS)));
        idle.add(Pair.of(priority++, new FetchBoneMealFromChestBehavior(WORK_SPEED, SEED_SEARCH_RADIUS, WORK_RADIUS)));
        idle.add(Pair.of(priority++, new FertilizeCropsBehavior(WORK_SPEED, WORK_RADIUS)));
        idle.add(Pair.of(priority++, new TillFarmlandBehavior(WORK_SPEED, WORK_RADIUS)));

        idle.add(Pair.of(priority++, new BrewPotionsBehavior(WORK_SPEED, WORK_RADIUS)));

        idle.add(Pair.of(priority, new FollowOwnerBehavior(FOLLOW_SPEED, FOLLOW_START_DISTANCE, FOLLOW_STOP_DISTANCE)));

        return idle.build();
    }

    public static Brain<@NotNull AbstractMinion> makeBrain(Brain<@NotNull AbstractMinion> brain) {
        brain.setCoreActivities(Set.of(Activity.CORE));
        brain.setDefaultActivity(Activity.IDLE);
        brain.useDefaultActivity();
        return brain;
    }
}