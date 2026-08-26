// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class OverworldColoredClayPitsTest {
    private static final long FIXTURE_SEED = 602_214_076_000L;

    @Test
    void catalogLocksTheFourLegacyRegistrationsBlocksDropsAndLines() {
        assertEquals(
            List.of("pit.clay.brown", "pit.clay.yellow", "pit.clay.blue", "pit.clay.white"),
            OverworldColoredClayPits.definitions().stream()
                .map(ColoredClayPitDefinition::legacyRegistration).toList()
        );
        assertEquals(
            List.of(593, 595, 596, 597),
            OverworldColoredClayPits.definitions().stream()
                .map(ColoredClayPitDefinition::legacyLine).toList()
        );
        assertEquals(
            List.of("brown_clay", "yellow_clay", "blue_clay", "white_clay"),
            OverworldColoredClayPits.definitions().stream()
                .map(definition -> definition.targetBlock().path()).toList()
        );
        assertEquals(
            List.of(
                "standalone_multi_item_food_12310",
                "standalone_multi_item_food_12312",
                "standalone_multi_item_food_12313",
                "standalone_multi_item_food_12314"
            ),
            OverworldColoredClayPits.definitions().stream()
                .map(definition -> definition.dropItem().path()).toList()
        );
    }

    @Test
    void saltsAreDistinctStableAndProduceFourDistinctStreams() {
        assertEquals(0x4252_4f57_4e43_4c59L, OverworldColoredClayPits.BROWN_SELECTION_SALT);
        assertEquals(0x5945_4c4c_4f57_434cL, OverworldColoredClayPits.YELLOW_SELECTION_SALT);
        assertEquals(0x424c_5545_434c_4159L, OverworldColoredClayPits.BLUE_SELECTION_SALT);
        assertEquals(0x5748_4954_4543_4c59L, OverworldColoredClayPits.WHITE_SELECTION_SALT);

        Set<Long> salts = OverworldColoredClayPits.definitions().stream()
            .map(ColoredClayPitDefinition::selectionSalt)
            .collect(Collectors.toUnmodifiableSet());
        assertEquals(4, salts.size());
        assertFalse(salts.contains(ClayPitCandidate.VANILLA_SELECTION_SALT));

        assertTrue(selected(-100, -95, OverworldColoredClayPits.BROWN_SELECTION_SALT));
        assertTrue(selected(-100, 91, OverworldColoredClayPits.YELLOW_SELECTION_SALT));
        assertTrue(selected(-100, 81, OverworldColoredClayPits.BLUE_SELECTION_SALT));
        assertTrue(selected(-100, -78, OverworldColoredClayPits.WHITE_SELECTION_SALT));
        assertFalse(selected(-100, -95, OverworldColoredClayPits.YELLOW_SELECTION_SALT));
    }

    @Test
    void catalogAndSelectionRejectMalformedSalts() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ColoredClayPitDefinition(
                "pit.clay.invalid",
                1,
                new org.gt6modern.core.registry.NamespacedId("gt6modern", "invalid_clay"),
                new org.gt6modern.core.registry.NamespacedId("gt6modern", "invalid_drop"),
                0L
            )
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new ClayPitCandidate(0, 0).isSelected(FIXTURE_SEED, 1, 320, 0L)
        );
    }

    private static boolean selected(int chunkX, int chunkZ, long salt) {
        return new ClayPitCandidate(chunkX, chunkZ).isSelected(FIXTURE_SEED, 1, 320, salt);
    }
}
