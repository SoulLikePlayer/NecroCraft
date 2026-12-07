package net.necrocraft.world.entity.ai.brain;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.schedule.Activity;
import net.necrocraft.world.entity.ai.brain.behavior.*;
import net.necrocraft.world.entity.minion.AbstractMinion;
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

    private static Brain.@Nullable Provider<@NotNull AbstractMinion> provider;

    private MinionAi() {}

    public static Brain.Provider<AbstractMinion> provider() {
        if (provider == null) {
            provider = Brain.provider(
                    List.of(ModSensorTypes.OWNER_COMBAT.get(),
                            ModSensorTypes.HUNT_PREY.get()),
                    MinionAi::activities);
        }
        return provider;
    }

    private static List<ActivityData<AbstractMinion>> activities(AbstractMinion minion) {
        return List.of(
                ActivityData.create(
                        Activity.CORE,
                        ImmutableList.of(
                                Pair.of(0, new ClearInvalidTargetBehavior()),
                                Pair.of(1, new NemesisTargetBehavior()),
                                Pair.of(2, new AssistOwnerBehavior()),
                                Pair.of(3, new HuntPreyBehavior()))),
                ActivityData.create(
                        Activity.IDLE,
                        ImmutableList.of(
                                Pair.of(0, new StoreItemsInContainerBehavior(STORE_SPEED)),
                                Pair.of(1, new FarmCropsBehavior(WORK_SPEED, WORK_RADIUS)),
                                Pair.of(2, new PlantSeedsBehavior(WORK_SPEED, WORK_RADIUS)),
                                Pair.of(3, new TillFarmlandBehavior(WORK_SPEED, WORK_RADIUS)),
                                Pair.of(4, new FollowOwnerBehavior(FOLLOW_SPEED, FOLLOW_START_DISTANCE, FOLLOW_STOP_DISTANCE)))));
    }

    public static Brain<AbstractMinion> makeBrain(Brain<AbstractMinion> brain) {
        brain.setCoreActivities(Set.of(Activity.CORE));
        brain.setDefaultActivity(Activity.IDLE);
        brain.useDefaultActivity();
        return brain;
    }
}