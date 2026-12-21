package net.necrocraft.world.entity.minion;

/**
 * Capabilities that can be granted to a minion. Each permission is independent.
 * <p>
 * Add new constants <b>at the end</b> so existing ordinals do not shift.
 */
public enum MinionPermission {
    AUTO_PLANT,
    AUTO_TILL,
    AUTO_FERTILIZE,
    SEED_SCAVENGING,
    ONLY_RECOLT_NETHER_WART,
    ONLY_RECOLT_KELP,

    CAN_BREW,
    CAN_FILL_WATER_BOTTLES,
    CAN_BREWING_SPLASH_POTION,
    CAN_BREWING_LINGERING_POTION,
    CAN_BREWING_INVERTED_POTION,

    DOUBLE_DROPS,

    USE_ADVANCED_METHOD_FOR_PROFESSION,

    CAN_BREWING_SUPERIOR_POTION,
    CAN_HARVEST_IN_THE_AREA,

    DONT_LOOK_AT_THE_PLAYER
}