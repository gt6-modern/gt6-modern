// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Locale;
import java.util.Map;

/**
 * P12-H02 C1-second (T-H02-20): world-block texture replacements. Each entry
 * maps a standalone catalog block to an exact byte-identical copy of the
 * pinned legacy {@code iconsets} texture (CC0, non-logo); per-file SHA-256
 * values are recorded in docs/assets/ASSET_PROVENANCE.md.
 */
public final class WorldBlockTextureCatalog {
    private static final Map<String, String> LEGACY_SOURCES = Map.ofEntries(
        Map.entry("asphalt", "ASPHALT"),
        Map.entry("cfoam_fresh", "CFOAM_FRESH"),
        Map.entry("concrete", "CONCRETE"),
        Map.entry("concrete_reinforced", "CONCRETE_REINFORCED"),
        Map.entry("sand_magnetite", "SAND_MAGNETITE"),
        Map.entry("sand_basaltic_mineral", "SAND_BASALT_MAGNETITE"),
        Map.entry("sand_granitic_mineral", "SAND_GRANITE_MAGNETITE"),
        Map.entry("rail_booster_adamantium", "RAIL_BOOSTER_ADAMANTIUM"),
        Map.entry("rail_booster_aluminium", "RAIL_BOOSTER_ALUMINIUM"),
        Map.entry("rail_booster_bronze", "RAIL_BOOSTER_BRONZE"),
        Map.entry("rail_booster_magnalium", "RAIL_BOOSTER_MAGNALIUM"),
        Map.entry("rail_booster_stainlesssteel", "RAIL_BOOSTER_STAINLESSSTEEL"),
        Map.entry("rail_booster_steel", "RAIL_BOOSTER_STEEL"),
        Map.entry("rail_booster_titanium", "RAIL_BOOSTER_TITANIUM"),
        Map.entry("rail_booster_tungsten", "RAIL_BOOSTER_TUNGSTEN"),
        Map.entry("rail_booster_tungstencarbide", "RAIL_BOOSTER_TUNGSTENCARBIDE"),
        Map.entry("rail_booster_tungstensteel", "RAIL_BOOSTER_TUNGSTENSTEEL"),
        Map.entry("rail_detector_adamantium", "RAIL_DETECTOR_ADAMANTIUM"),
        Map.entry("rail_detector_aluminium", "RAIL_DETECTOR_ALUMINIUM"),
        Map.entry("rail_detector_bronze", "RAIL_DETECTOR_BRONZE"),
        Map.entry("rail_detector_magnalium", "RAIL_DETECTOR_MAGNALIUM"),
        Map.entry("rail_detector_stainlesssteel", "RAIL_DETECTOR_STAINLESSSTEEL"),
        Map.entry("rail_detector_steel", "RAIL_DETECTOR_STEEL"),
        Map.entry("rail_detector_titanium", "RAIL_DETECTOR_TITANIUM"),
        Map.entry("rail_detector_tungsten", "RAIL_DETECTOR_TUNGSTEN"),
        Map.entry("rail_detector_tungstencarbide", "RAIL_DETECTOR_TUNGSTENCARBIDE"),
        Map.entry("rail_detector_tungstensteel", "RAIL_DETECTOR_TUNGSTENSTEEL")
    );

    private WorldBlockTextureCatalog() {
    }

    /** Imported world texture for the block, or null when uncovered. */
    public static String worldTexture(String blockPath) {
        if (!LEGACY_SOURCES.containsKey(blockPath.toLowerCase(Locale.ROOT))) {
            return null;
        }
        return "gt6modern:block/world/" + blockPath.toLowerCase(Locale.ROOT);
    }

    public static int coveredCount() {
        return LEGACY_SOURCES.size();
    }

    public static String legacySource(String blockPath) {
        return LEGACY_SOURCES.get(blockPath.toLowerCase(Locale.ROOT));
    }
}
