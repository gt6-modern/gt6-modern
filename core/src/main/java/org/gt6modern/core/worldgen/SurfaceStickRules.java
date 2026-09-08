// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.function.IntUnaryOperator;

/** Clean-install MultiTileEntityStick drop/geometry rules. */
public final class SurfaceStickRules {
    private SurfaceStickRules() { }
    /** Empty material means the vanilla stick fallback. */
    public static String material(String vanillaBiomePath, IntUnaryOperator random) {
        String biome = vanillaBiomePath.toLowerCase(java.util.Locale.ROOT);
        String preferred;
        if (biome.contains("spruce") || biome.contains("taiga") || biome.contains("boreal")) preferred = "spruce";
        else if (biome.contains("birch")) preferred = "birch";
        else if (biome.contains("jungle")) preferred = "jungle";
        else if (biome.contains("savann")) preferred = "acacia";
        else if (biome.equals("dark_forest") || biome.contains("roofed") || biome.contains("dark_oak")) preferred = "dark_oak";
        else if (biome.contains("alpine") || biome.contains("ice") || biome.contains("cold") || biome.contains("snow") || biome.contains("frost") || biome.contains("polar")) return "wood_frozen";
        else if (biome.contains("swamp") || biome.contains("marsh") || biome.contains("moor") || biome.contains("mire") || biome.contains("bog")) return "wood_mossy";
        else if (biome.contains("badlands") || biome.contains("mesa") || biome.contains("desert") || biome.contains("sahara") || biome.contains("waste")) return "wood_dead";
        else preferred = "";
        return switch (random.applyAsInt(16)) {
            case 0 -> "wood_dead"; case 1 -> "wood_mossy"; case 2 -> "wood_rotten"; default -> preferred;
        };
    }
    public static int fortuneCount(int fortune, IntUnaryOperator random) {
        return 1 + random.applyAsInt(1 + Math.max(0, fortune));
    }
}
