package net.necrocraft.world.entity.minion;

import net.minecraft.resources.Identifier;
import net.necrocraft.core.NecroCraft;

import javax.annotation.Nullable;

public enum MinionProfession {
    NONE(null),
    FARMER(vanilla("farmer")),
    FISHERMAN(vanilla("fisherman")),
    SHEPHERD(vanilla("shepherd")),
    FLETCHER(vanilla("fletcher")),
    CARTOGRAPHER(vanilla("cartographer"));

    private final @Nullable Identifier texture;

    MinionProfession(@Nullable Identifier texture) {
        this.texture = texture;
    }

    public @Nullable Identifier getTexture() {
        return this.texture;
    }

    public static MinionProfession byId(int id) {
        MinionProfession[] values = values();
        return id >= 0 && id < values.length ? values[id] : NONE;
    }

    private static Identifier vanilla(String name) {
        return Identifier.withDefaultNamespace("textures/entity/villager/profession/" + name + ".png");
    }
}