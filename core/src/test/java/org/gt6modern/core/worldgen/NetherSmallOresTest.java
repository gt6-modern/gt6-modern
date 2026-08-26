// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Locks the T127G-W-I1 Nether small-ore slice to legacy L849-L851. */
class NetherSmallOresTest {
    @Test
    void catalogKeepsTheThreeLegacyRegistrationsInOrder() {
        List<SmallOreDefinition> definitions = NetherSmallOres.catalog().definitions();
        assertEquals(3, definitions.size());
        assertEntry(definitions.get(0), "niter", 10, 120, 32, "niter");
        assertEntry(definitions.get(1), "efrine", 90, 120, 8, "efrine");
        assertEntry(definitions.get(2), "cinnabar", 5, 250, 16, "cinnabar");
        assertTrue(NetherSmallOres.catalog().isBiomeAgnostic());
    }

    @Test
    void catalogMatchesOnlyTheNether() {
        assertEquals(
            28,
            NetherSmallOres.catalog().plan(location("minecraft:the_nether"), bound -> 0).size()
        );
        assertTrue(
            NetherSmallOres.catalog().plan(location("minecraft:overworld"), bound -> 0).isEmpty()
        );
        assertTrue(
            NetherSmallOres.catalog().plan(location("minecraft:the_end"), bound -> 0).isEmpty()
        );
    }

    @Test
    void minimumAndMaximumDrawsLockCountsAndXyzRollOrder() {
        List<Integer> bounds = new ArrayList<>();
        List<SmallOreCatalog.PlannedSmallOre> minimum = NetherSmallOres.catalog().plan(
            location("minecraft:the_nether"),
            bound -> {
                bounds.add(bound);
                return 0;
            }
        );
        assertEquals(28, minimum.size());
        assertEquals(List.of(33, 16, 110, 16), bounds.subList(0, 4));
        assertEquals(0, minimum.get(0).localX());
        assertEquals(10, minimum.get(0).y());
        assertEquals(0, minimum.get(0).localZ());

        List<SmallOreCatalog.PlannedSmallOre> maximum = NetherSmallOres.catalog().plan(
            location("minecraft:the_nether"), bound -> bound - 1
        );
        assertEquals(56, maximum.size());
        assertEquals(15, maximum.get(0).localX());
        assertEquals(119, maximum.get(0).y());
        assertEquals(15, maximum.get(0).localZ());
        assertEquals(249, maximum.get(maximum.size() - 1).y());
    }

    @Test
    void scriptedTraceLocksCountThenDistinctXThenYThenZDraws() {
        SmallOreDefinition niter = NetherSmallOres.catalog().definitions().get(0);
        SmallOreCatalog oneEntry = new SmallOreCatalog(List.of(
            new SmallOreDefinition(
                niter.id(),
                true,
                niter.minimumYInclusive(),
                niter.maximumYExclusive(),
                1,
                niter.primaryMaterial(),
                niter.placementScope()
            )
        ));
        List<Integer> expectedBounds = List.of(2, 16, 110, 16);
        List<Integer> scriptedDraws = List.of(1, 3, 7, 11);
        int[] call = {0};

        List<SmallOreCatalog.PlannedSmallOre> planned = oneEntry.plan(
            location("minecraft:the_nether"),
            bound -> {
                int index = call[0]++;
                assertTrue(index < scriptedDraws.size(), "unexpected extra RNG draw");
                assertEquals(expectedBounds.get(index), bound, "RNG bound at call " + index);
                return scriptedDraws.get(index);
            }
        );

        assertEquals(scriptedDraws.size(), call[0], "scripted RNG must be exhausted");
        assertEquals(1, planned.size());
        assertEquals(3, planned.get(0).localX());
        assertEquals(17, planned.get(0).y());
        assertEquals(11, planned.get(0).localZ());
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
        assertEquals(
            Map.of("niter", 3_969, "efrine", 990, "cinnabar", 2_016),
            totals
        );
        assertEquals(6_975, first.size());
    }

    @Test
    void malformedDefinitionsAndDuplicateCatalogIdsAreRejected() {
        SmallOreDefinition first = NetherSmallOres.catalog().definitions().get(0);
        assertThrows(IllegalArgumentException.class, () -> new SmallOreDefinition(
            first.id(), true, 10, 10, first.amount(), first.primaryMaterial(),
            first.placementScope()
        ));
        assertThrows(IllegalArgumentException.class, () -> new SmallOreDefinition(
            first.id(), true, 10, 120, 0, first.primaryMaterial(),
            first.placementScope()
        ));
        assertThrows(
            IllegalArgumentException.class,
            () -> new SmallOreCatalog(List.of(first, first))
        );
    }

    private static List<SmallOreCatalog.PlannedSmallOre> sweep(Random random) {
        List<SmallOreCatalog.PlannedSmallOre> positions = new ArrayList<>();
        for (int chunk = 0; chunk < 169; chunk++) {
            positions.addAll(NetherSmallOres.catalog().plan(
                location("minecraft:the_nether"), random::nextInt
            ));
        }
        return List.copyOf(positions);
    }

    private static void assertEntry(
        SmallOreDefinition definition,
        String path,
        int minimumYInclusive,
        int maximumYExclusive,
        int amount,
        String primary
    ) {
        assertEquals("gt6modern:small/" + path, definition.id().toString());
        assertTrue(definition.enabledByDefault());
        assertEquals(minimumYInclusive, definition.minimumYInclusive());
        assertEquals(maximumYExclusive, definition.maximumYExclusive());
        assertEquals(amount, definition.amount());
        assertEquals("gt6modern:" + primary, definition.primaryMaterial().toString());
    }

    private static WorldgenLocation location(String dimension) {
        return new WorldgenLocation(
            NamespacedId.parse(dimension),
            java.util.Set.of(),
            NamespacedId.parse("minecraft:nether_wastes"),
            java.util.Set.of()
        );
    }
}
