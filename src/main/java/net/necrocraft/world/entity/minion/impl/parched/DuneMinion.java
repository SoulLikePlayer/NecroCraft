package net.necrocraft.world.entity.minion.impl.parched;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.necrocraft.world.effect.ModMobEffects;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

/**
 * Desert evolution of the {@link ParchedMinion}: its arrows and melee hits
 * inflict the Curse of the Sand. Sounds and synced bonuses are inherited.
 */
public class DuneMinion extends ParchedMinion {

    /**
     * @param type  the entity type this minion is instantiated from
     * @param level the level the minion is created in
     */
    public DuneMinion(EntityType<? extends @NotNull PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public @Nullable Holder<@NotNull MobEffect> getMinionEffect() {
        return ModMobEffects.CURSE_OF_THE_SAND;
    }
}