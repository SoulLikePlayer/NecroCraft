package net.necrocraft.world.entity.ai.brain;

import net.necrocraft.world.entity.ai.brain.behavior.CompositeStoragePolicy;
import net.necrocraft.world.entity.ai.brain.behavior.JobStoragePolicy;
import net.necrocraft.world.entity.ai.brain.behavior.farmer.FarmerStoragePolicy;

import java.util.List;

public final class MinionJobs {
    private MinionJobs() {}

    public static JobStoragePolicy storagePolicy(int farmWorkRadius) {
        return new CompositeStoragePolicy(List.of(
                new FarmerStoragePolicy(farmWorkRadius)
        ));
    }
}