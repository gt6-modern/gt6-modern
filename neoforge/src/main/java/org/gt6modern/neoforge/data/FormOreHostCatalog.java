// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;

/**
 * P12-H02 C1-second (T-H02-20): host mapping for the {@code form_ore_<host>}
 * catalog form blocks. Each block keeps a vanilla stone-family host (the same
 * designed presentation as the starter ore blocks) with the untinted gray
 * GT6 ore mask layered above it (D136: material-less blocks stay untinted
 * until the per-material block batch owns them).
 */
public final class FormOreHostCatalog {
    private static final Map<String, String> HOSTS = Map.ofEntries(
        Map.entry("andesite", "minecraft:block/andesite"),
        Map.entry("basalt", "minecraft:block/basalt"),
        Map.entry("bedrock", "minecraft:block/bedrock"),
        Map.entry("blackstone", "minecraft:block/blackstone"),
        Map.entry("deepslate", "minecraft:block/deepslate"),
        Map.entry("diorite", "minecraft:block/diorite"),
        Map.entry("end", "minecraft:block/end_stone"),
        Map.entry("endstone", "minecraft:block/end_stone"),
        Map.entry("gravel", "minecraft:block/gravel"),
        Map.entry("mud", "minecraft:block/mud"),
        Map.entry("nether", "minecraft:block/netherrack"),
        Map.entry("netherrack", "minecraft:block/netherrack"),
        Map.entry("red_sand", "minecraft:block/red_sand"),
        Map.entry("sand", "minecraft:block/sand"),
        Map.entry("sandstone", "minecraft:block/sandstone"),
        Map.entry("vanillagranite", "minecraft:block/granite"),
        Map.entry("vanillastone", "minecraft:block/stone"),
        Map.entry("darkprismarine", "minecraft:block/dark_prismarine"),
        Map.entry("lightprismarine", "minecraft:block/prismarine")
    );

    /** Fallback host for legacy/modded stones without a vanilla counterpart. */
    private static final String DEFAULT_HOST = "minecraft:block/stone";

    public static final String ORE_MASK_TEXTURE =
        "gt6modern:block/material/metallic/ore";

    private FormOreHostCatalog() {
    }

    public static boolean isFormOreBlock(String formBlockPath) {
        return formBlockPath.startsWith("form_ore_");
    }

    /** Vanilla host texture for the block's host token (total, never null). */
    public static String hostTexture(String formBlockPath) {
        String token = formBlockPath.substring("form_ore_".length());
        return HOSTS.getOrDefault(token, DEFAULT_HOST);
    }
}
