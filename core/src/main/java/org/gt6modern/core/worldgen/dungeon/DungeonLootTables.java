// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.dungeon;

import java.util.Map;

/**
 * The legacy ChestGenHooks to vanilla loot-table mapping (P12-G08 S8 loot
 * integration, D-4): dungeon loot containers carry the vanilla table id and
 * ride the S3 {@code gt6modern:chest_injection_*} global loot modifiers for
 * the GT6 injection pool.
 */
public final class DungeonLootTables {
    public static final String STRONGHOLD_LIBRARY = "minecraft:chests/stronghold_library";
    public static final String STRONGHOLD_CORRIDOR = "minecraft:chests/stronghold_corridor";
    public static final String STRONGHOLD_CROSSING = "minecraft:chests/stronghold_crossing";
    public static final String PYRAMID_DESERT_CHEST = "minecraft:chests/desert_pyramid";
    public static final String PYRAMID_JUNGLE_CHEST = "minecraft:chests/jungle_pyramid";
    public static final String VILLAGE_BLACKSMITH = "minecraft:chests/village_blacksmith";
    public static final String MINESHAFT_CORRIDOR = "minecraft:chests/abandoned_mineshaft";
    public static final String DUNGEON_CHEST = "minecraft:chests/simple_dungeon";
    public static final String BONUS_CHEST = "minecraft:chests/bonus_chest";

    /** The nine legacy Barracks loot-pool categories (legacy L108). */
    public static final Map<String, String> BY_LEGACY_CATEGORY = Map.ofEntries(
        Map.entry("strongholdLibrary", STRONGHOLD_LIBRARY),
        Map.entry("strongholdCorridor", STRONGHOLD_CORRIDOR),
        Map.entry("strongholdCrossing", STRONGHOLD_CROSSING),
        Map.entry("pyramidDesertChest", PYRAMID_DESERT_CHEST),
        Map.entry("pyramidJungleChest", PYRAMID_JUNGLE_CHEST),
        Map.entry("villageBlacksmith", VILLAGE_BLACKSMITH),
        Map.entry("mineshaftCorridor", MINESHAFT_CORRIDOR),
        Map.entry("dungeonChest", DUNGEON_CHEST),
        Map.entry("bonusChest", BONUS_CHEST));

    private DungeonLootTables() {}
}
