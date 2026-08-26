// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.registry.NamespacedId;

/** The four clean-install, default-enabled colored {@code WorldgenPit} registrations. */
public final class OverworldColoredClayPits {
    // ASCII-readable constants make the four modern deterministic streams auditable.
    public static final long BROWN_SELECTION_SALT = 0x4252_4f57_4e43_4c59L; // BROWNCLY
    public static final long YELLOW_SELECTION_SALT = 0x5945_4c4c_4f57_434cL; // YELLOWCL
    public static final long BLUE_SELECTION_SALT = 0x424c_5545_434c_4159L; // BLUECLAY
    public static final long WHITE_SELECTION_SALT = 0x5748_4954_4543_4c59L; // WHITECLY

    private static final List<ColoredClayPitDefinition> DEFINITIONS = validate(List.of(
        definition("brown", 593, "brown_clay", "standalone_multi_item_food_12310",
            BROWN_SELECTION_SALT),
        definition("yellow", 595, "yellow_clay", "standalone_multi_item_food_12312",
            YELLOW_SELECTION_SALT),
        definition("blue", 596, "blue_clay", "standalone_multi_item_food_12313",
            BLUE_SELECTION_SALT),
        definition("white", 597, "white_clay", "standalone_multi_item_food_12314",
            WHITE_SELECTION_SALT)
    ));

    private OverworldColoredClayPits() {
    }

    public static List<ColoredClayPitDefinition> definitions() {
        return DEFINITIONS;
    }

    private static ColoredClayPitDefinition definition(
        String legacySuffix,
        int legacyLine,
        String blockPath,
        String dropPath,
        long salt
    ) {
        return new ColoredClayPitDefinition(
            "pit.clay." + legacySuffix,
            legacyLine,
            new NamespacedId("gt6modern", blockPath),
            new NamespacedId("gt6modern", dropPath),
            salt
        );
    }

    private static List<ColoredClayPitDefinition> validate(
        List<ColoredClayPitDefinition> definitions
    ) {
        Set<String> registrations = new HashSet<>();
        Set<NamespacedId> blocks = new HashSet<>();
        Set<NamespacedId> drops = new HashSet<>();
        Set<Long> salts = new HashSet<>();
        for (ColoredClayPitDefinition definition : definitions) {
            if (!registrations.add(definition.legacyRegistration())
                    || !blocks.add(definition.targetBlock())
                    || !drops.add(definition.dropItem())
                    || !salts.add(definition.selectionSalt())) {
                throw new IllegalStateException("Duplicate colored clay pit identity");
            }
        }
        return List.copyOf(definitions);
    }
}
