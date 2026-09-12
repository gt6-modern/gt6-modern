// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Shared source identities from the legacy WoodDictionary registration boundary. */
final class OreDictionaryWoodSources {
    private static final String RUBBER_LOG = "gt6modern:rubber_log";
    private static final List<String> GT_TREE_LOGS = List.of(
        RUBBER_LOG, "gt6modern:maple_log", "gt6modern:willow_log",
        "gt6modern:bluemahoe_log", "gt6modern:hazel_log",
        "gt6modern:cinnamon_log", "gt6modern:coconut_log",
        "gt6modern:rainbowood_log", "gt6modern:bluespruce_log");
    private static final Set<String> WOOD_DICTIONARY_LOGS = Set.of(
        "minecraft:oak_log", "minecraft:spruce_log", "minecraft:birch_log",
        "minecraft:jungle_log", "minecraft:acacia_log", "minecraft:dark_oak_log",
        RUBBER_LOG, "gt6modern:maple_log", "gt6modern:willow_log",
        "gt6modern:bluemahoe_log", "gt6modern:hazel_log",
        "gt6modern:cinnamon_log", "gt6modern:coconut_log",
        "gt6modern:rainbowood_log", "gt6modern:bluespruce_log");
    private static final Set<String> WOOD_DICTIONARY_PLANKS = Set.of(
        "minecraft:oak_planks", "minecraft:spruce_planks", "minecraft:birch_planks",
        "minecraft:jungle_planks", "minecraft:acacia_planks", "minecraft:dark_oak_planks",
        "gt6modern:planks", "gt6modern:planks_fireproof",
        "gt6modern:planks2", "gt6modern:planks2_fireproof");

    private OreDictionaryWoodSources() {}

    static List<Item> includeGtTreeLogs(List<Item> taggedLogs) {
        var byId = new LinkedHashMap<String, Item>();
        taggedLogs.forEach(item -> byId.put(id(item), item));
        for (String value : GT_TREE_LOGS) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(value));
            if (item != Items.AIR) byId.putIfAbsent(value, item);
        }
        return new ArrayList<>(byId.values());
    }

    static boolean isWoodDictionaryLog(String itemId) {
        return WOOD_DICTIONARY_LOGS.contains(itemId);
    }

    static boolean isWoodDictionaryPlank(String itemId) {
        return WOOD_DICTIONARY_PLANKS.contains(itemId);
    }

    static String sourceName(Item item) {
        return id(item).equals(RUBBER_LOG) ? "logRubber" : "logWood";
    }

    private static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
}
