package net.necrocraft.sounds;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.necrocraft.core.NecroCraft;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

public class ModSounds {

    public static final DeferredRegister<@NotNull SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, NecroCraft.MODID);

    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> RIME_BREAKER_AMBIENT = entity("rime_breaker", "ambient");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> RIME_BREAKER_STEP = entity("rime_breaker", "step");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> RIME_BREAKER_HURT = entity("rime_breaker", "hurt");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> RIME_BREAKER_DEATH = entity("rime_breaker", "death");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> RIME_BREAKER_ROAR = entity("rime_breaker", "roar");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> RIME_BREAKER_SCRAPE = entity("rime_breaker", "scrape");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> RIME_BREAKER_CHARGE = entity("rime_breaker", "charge");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> RIME_BREAKER_IMPACT = entity("rime_breaker", "impact");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> RIME_BREAKER_STUNNED = entity("rime_breaker", "stunned");

    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> SKELETON_WOLF_HORN_CALL = item("skeleton_wolf_horn", "call");

    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> SKELETON_WOLF_AMBIENT = entity("skeleton_wolf", "ambient");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> SKELETON_WOLF_STEP = entity("skeleton_wolf", "step");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> SKELETON_WOLF_HURT = entity("skeleton_wolf", "hurt");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> SKELETON_WOLF_DEATH = entity("skeleton_wolf", "death");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> SKELETON_WOLF_GROWL = entity("skeleton_wolf", "growl");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> SKELETON_WOLF_HOWL = entity("skeleton_wolf", "howl");

    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent>  CARRION_TOAD_AMBIENT = entity("carrion_toad", "ambient");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent>  CARRION_TOAD_SONG = entity("carrion_toad", "song");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent>  CARRION_TOAD_HURT = entity("carrion_toad","hurt");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent>  CARRION_TOAD_DEATH = entity("carrion_toad","death");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent>  CARRION_TOAD_STEP = entity("carrion_toad", "step");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent>  CARRION_TOAD_TONGUE = entity("carrion_toad", "tongue");
    public static final DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent>  CARRION_TOAD_EAT = entity("carrion_toad", "eat");

    private static DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> entity(String mob, String action) {
        String path = "entity." + mob + "." + action;
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(NecroCraft.MODID, path)));
    }

    private static DeferredHolder<@NotNull SoundEvent, @NotNull SoundEvent> item(String item, String action) {
        String path = "item." + item + "." + action;
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(NecroCraft.MODID, path)));
    }
}