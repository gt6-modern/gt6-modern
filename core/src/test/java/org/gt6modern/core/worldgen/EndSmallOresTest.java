// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * T127G-W-END (D122; renumbers the void predeclared D103): the GEN_END membership of the legacy small-ore
 * registrations, Loader_Worldgen.java L836-L845.
 */
class EndSmallOresTest {
    @Test
    void catalogHoldsTheNineEndEntriesInLegacyLineOrder() {
        List<SmallOreDefinition> definitions = EndSmallOres.catalog().definitions();
        assertEquals(9, definitions.size());
        // L836 ore.small.coltan (1, 250, 4) — the Y band is verbatim (D122; renumbers the void predeclared D103).
        assertEntry(definitions.get(0), "coltan", 1, 250, 4, "coltan");
        // L837 ore.small.platinum (20, 40, 6).
        assertEntry(definitions.get(1), "platinum", 20, 40, 6, "platinum");
        // L838 ore.small.iridium (20, 40, 6).
        assertEntry(definitions.get(2), "iridium", 20, 40, 6, "iridium");
        // L839 ore.small.sperrylite (20, 40, 4).
        assertEntry(definitions.get(3), "sperrylite", 20, 40, 4, "sperrylite");
        // L840 ore.small.cooperite (20, 40, 4).
        assertEntry(definitions.get(4), "cooperite", 20, 40, 4, "cooperite");
        // L841 ore.small.naquadah (10, 80, 6).
        assertEntry(definitions.get(5), "naquadah", 10, 80, 6, "naquadah");
        // L842 ore.small.trinium (10, 80, 12).
        assertEntry(definitions.get(6), "trinium", 10, 80, 12, "trinium");
        // L844 ore.small.endium (10, 80, 32).
        assertEntry(definitions.get(7), "endium", 10, 80, 32, "endium");
        // L845 ore.small.sugilite (10, 80, 16).
        assertEntry(definitions.get(8), "sugilite", 10, 80, 16, "sugilite");

        for (SmallOreDefinition definition : definitions) {
            assertTrue(definition.enabledByDefault());
        }
        assertTrue(EndSmallOres.catalog().isBiomeAgnostic());
    }

    @Test
    void catalogMatchesOnlyTheEnd() {
        assertTrue(EndSmallOres.catalog()
            .plan(location("minecraft:overworld"), alwaysZero()).isEmpty());
        assertTrue(EndSmallOres.catalog()
            .plan(location("minecraft:the_nether"), alwaysZero()).isEmpty());
        assertTrue(!EndSmallOres.catalog()
            .plan(location("minecraft:the_end"), alwaysZero()).isEmpty());
    }

    @Test
    void planMirrorsTheLegacyPerChunkCountAndDrawOrder() {
        // All draws zero: count = max(1, amount/2). Per entry:
        // 2,3,3,2,2,3,6,16,8 = 45.
        List<SmallOreCatalog.PlannedSmallOre> planned = EndSmallOres.catalog()
            .plan(location("minecraft:the_end"), alwaysZero());
        assertEquals(45, planned.size());
        List<SmallOreDefinition> definitions = EndSmallOres.catalog().definitions();
        int index = 0;
        for (SmallOreDefinition definition : definitions) {
            int expected = Math.max(1, definition.amount() / 2);
            for (int i = 0; i < expected; i++) {
                SmallOreCatalog.PlannedSmallOre position = planned.get(index++);
                assertEquals(0, position.localX());
                assertEquals(0, position.localZ());
                assertEquals(definition.minimumYInclusive(), position.y());
            }
        }
        assertEquals(planned.size(), index);
        // Bounded draws keep positions inside the verbatim Y bands.
        List<SmallOreCatalog.PlannedSmallOre> maximum = EndSmallOres.catalog()
            .plan(location("minecraft:the_end"), bound -> bound - 1);
        // The last planned position belongs to the last definition
        // (sugilite, band 10..80): 10 + (70-1) = 79.
        assertEquals(79, maximum.get(maximum.size() - 1).y());
        // The first (coltan) tops out at 1 + (250-1) - 1 = 249.
        assertEquals(249, maximum.get(0).y());
    }

    @Test
    void fixedSeedSweepIsDeterministicAndLocksPerMaterialTotals() {
        List<SmallOreCatalog.PlannedSmallOre> first = sweep(new Random(602_214_076_000L));
        List<SmallOreCatalog.PlannedSmallOre> second = sweep(new Random(602_214_076_000L));
        assertEquals(first, second);

        Map<String, Integer> totals = new LinkedHashMap<>();
        first.forEach(position -> totals.merge(
            position.definition().primaryMaterial().value().path(), 1, Integer::sum
        ));
        // Locked fixed-seed (602,214,076,000) 169-chunk totals — amount
        // ratios: coltan 4, platinum/iridium 6, sperrylite/cooperite 4,
        // naquadah 6, trinium 12, endium 32, sugilite 16.
        assertEquals(
            java.util.Map.of(
                "coltan", 472, "platinum", 739, "iridium", 757,
                "sperrylite", 481, "cooperite", 475, "naquadah", 735,
                "trinium", 1_453, "endium", 3_920, "sugilite", 1_999
            ),
            totals
        );
        // 472 + 739 + 757 + 481 + 475 + 735 + 1453 + 3920 + 1999.
        assertEquals(11_031, first.size());
    }

    private static void assertEntry(
        SmallOreDefinition definition,
        String path,
        int minimumYInclusive,
        int maximumYExclusive,
        int amount,
        String materialPath
    ) {
        assertEquals("gt6modern:small/" + path, definition.id().toString());
        assertEquals(minimumYInclusive, definition.minimumYInclusive());
        assertEquals(maximumYExclusive, definition.maximumYExclusive());
        assertEquals(amount, definition.amount());
        assertEquals(materialPath, definition.primaryMaterial().value().path());
    }

    private static WorldgenLocation location(String dimension) {
        return new WorldgenLocation(
            org.gt6modern.core.registry.NamespacedId.parse(dimension),
            java.util.Set.of(),
            org.gt6modern.core.registry.NamespacedId.parse("minecraft:plains"),
            java.util.Set.of()
        );
    }

    private static SmallOreCatalog.ChunkRollSource alwaysZero() {
        return bound -> 0;
    }

    private static List<SmallOreCatalog.PlannedSmallOre> sweep(Random random) {
        List<SmallOreCatalog.PlannedSmallOre> positions = new ArrayList<>();
        for (int chunk = 0; chunk < 169; chunk++) {
            positions.addAll(EndSmallOres.catalog().plan(
                location("minecraft:the_end"), random::nextInt
            ));
        }
        return List.copyOf(positions);
    }
}
