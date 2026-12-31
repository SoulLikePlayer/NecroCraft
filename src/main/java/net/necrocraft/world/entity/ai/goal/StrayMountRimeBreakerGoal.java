package net.necrocraft.world.entity.ai.goal;

import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.skeleton.Stray;
import net.necrocraft.world.entity.monster.skeleton.RimeBreaker;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.Comparator;
import java.util.EnumSet;

@EventBusSubscriber(modid = "necrocraft")
public class StrayMountRimeBreakerGoal extends Goal {

    private static final double RANGE = 12.0;
    private static final double SPEED = 1.2;
    private static final int GIVE_UP_TICKS = 200;

    private final Stray stray;
    private RimeBreaker mount;
    private int searchDelay;
    private int ticks;

    public StrayMountRimeBreakerGoal(Stray stray) {
        this.stray = stray;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide()
                && event.getEntity() instanceof Stray stray
                && stray.getType() == EntityTypes.STRAY) {
            stray.goalSelector.addGoal(1, new StrayMountRimeBreakerGoal(stray));
        }
    }

    @Override
    public boolean canUse() {
        if (stray.isPassenger() || stray.isVehicle()) return false;
        if (--searchDelay > 0) return false;
        searchDelay = reducedTickDelay(20);

        mount = stray.level().getEntitiesOfClass(RimeBreaker.class,
                        stray.getBoundingBox().inflate(RANGE), RimeBreaker::canBeMounted)
                .stream()
                .min(Comparator.comparingDouble(stray::distanceToSqr))
                .orElse(null);

        return mount != null && isClosestStray() && stray.getNavigation().createPath(mount, 0) != null;
    }

    private boolean isClosestStray() {
        double own = stray.distanceToSqr(mount);
        return stray.level().getEntitiesOfClass(Stray.class, mount.getBoundingBox().inflate(RANGE),
                        other -> other != stray && other.isAlive() && !other.isPassenger()
                                && other.getType() == EntityTypes.STRAY)
                .stream()
                .noneMatch(other -> other.distanceToSqr(mount) < own);
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < GIVE_UP_TICKS && !stray.isPassenger() && mount.canBeMounted()
                && stray.distanceToSqr(mount) < RANGE * RANGE * 2;
    }

    @Override
    public void start() {
        ticks = 0;
        stray.getNavigation().moveTo(mount, SPEED);
    }

    @Override
    public void tick() {
        ticks++;
        stray.getLookControl().setLookAt(mount, 30.0F, 30.0F);
        if (stray.getBoundingBox().inflate(0.6).intersects(mount.getBoundingBox())) {
            stray.startRiding(mount);
        } else if (ticks % 10 == 0) {
            stray.getNavigation().moveTo(mount, SPEED);
        }
    }

    @Override
    public void stop() {
        mount = null;
        stray.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}