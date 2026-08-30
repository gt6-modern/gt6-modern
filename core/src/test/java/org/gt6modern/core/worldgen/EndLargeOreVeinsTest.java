// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * T127G-W-END (D122; renumbers the void predeclared D103): the ORE_END membership of the legacy large-vein
 * registrations, Loader_Worldgen.java L904-L919.
 */
class EndLargeOreVeinsTest {
    @Test
    void catalogHoldsTheFiveEndVeinsInStableIdentityOrder() {
        // The catalog stores definitions sorted by vein id (deterministic;
        // unlike small ores, vein selection is weight-competed so storage
        // order is not behavior-relevant).
        List<OreVeinDefinition> definitions = EndLargeOreVeins.catalog().definitions();
        assertEquals(5, definitions.size());
        // Loader_Worldgen.java L906 ore.large.cassiterite
        // (40, 90, 170, 5, 24, Stannite/Kesterite/Huebnerite/Cassiterite) —
        // heights verbatim (D122; renumbers the void predeclared D103); first dimension slice of this vein
        // anywhere in the modern port.
        assertVein(definitions.get(0), "end/cassiterite", 40, 90, 170, 5, 24);
        // L905 ore.large.molybdenum (20, 50, 5, 3, 16).
        assertVein(definitions.get(1), "end/molybdenum", 20, 50, 5, 3, 16);
        // L918 ore.large.naquadah (10, 60, 10, 4, 32).
        assertVein(definitions.get(2), "end/naquadah", 10, 60, 10, 4, 32);
        // L904 ore.large.platinum (40, 50, 5, 3, 16, Cooperite/Pd/
        // Sperrylite/Ir).
        assertVein(definitions.get(3), "end/platinum", 40, 50, 5, 3, 16);
        // L919 ore.large.trinium (10, 90, 100, 1, 12).
        assertVein(definitions.get(4), "end/trinium", 10, 90, 100, 1, 12);

        for (OreVeinDefinition definition : definitions) {
            assertTrue(definition.enabledByDefault());
        }
        assertTrue(EndLargeOreVeins.catalog().isBiomeAgnostic());
    }

    @Test
    void roleMaterialsMatchTheLegacyConstructorOrder() {
        List<OreVeinDefinition> definitions = EndLargeOreVeins.catalog().definitions();
        assertEquals(
            List.of("cassiterite", "huebnerite", "kesterite", "stannite"),
            definitions.get(0).materials().distinctMaterials().stream()
                .map(material -> material.value().path()).sorted().toList()
        );
        assertEquals(
            List.of("cooperite", "iridium", "palladium", "sperrylite"),
            definitions.get(3).materials().distinctMaterials().stream()
                .map(material -> material.value().path()).sorted().toList()
        );
        // The naquadah/trinium mono-material veins.
        assertEquals(
            1, definitions.get(2).materials().distinctMaterials().size());
        assertEquals("naquadah", definitions.get(2).materials().top().orElseThrow()
            .value().path());
        assertEquals("trinium", definitions.get(4).materials().top().orElseThrow()
            .value().path());
    }

    @Test
    void catalogMatchesOnlyTheEnd() {
        WorldgenLocation end = location("minecraft:the_end");
        WorldgenLocation overworld = location("minecraft:overworld");
        assertEquals(5, EndLargeOreVeins.catalog().definitions().stream()
            .filter(definition -> definition.placementScope().matches(end))
            .count());
        assertTrue(EndLargeOreVeins.catalog().definitions().stream()
            .noneMatch(definition -> definition.placementScope().matches(overworld)));
    }

    private static void assertVein(
        OreVeinDefinition definition,
        String id,
        int minimumBaseY,
        int maximumLayerYExclusive,
        int weight,
        int density,
        int size
    ) {
        assertEquals("gt6modern:" + id, definition.id().toString());
        assertEquals(
            minimumBaseY,
            definition.heightRange().minimumBaseYInclusive(),
            id + " min Y"
        );
        assertEquals(
            maximumLayerYExclusive,
            definition.heightRange().maximumLayerYExclusive(),
            id + " max Y"
        );
        assertEquals(weight, definition.selectionWeight(), id + " weight");
        assertEquals(density, definition.density(), id + " density");
        assertEquals(size, definition.horizontalSizeBlocks(), id + " size");
    }

    private static WorldgenLocation location(String dimension) {
        return new WorldgenLocation(
            NamespacedId.parse(dimension),
            java.util.Set.of(),
            NamespacedId.parse("minecraft:plains"),
            java.util.Set.of()
        );
    }
}
