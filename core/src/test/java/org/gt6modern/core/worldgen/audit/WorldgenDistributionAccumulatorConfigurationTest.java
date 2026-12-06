// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link WorldgenDistributionAccumulator}'s configuration guards and snapshot
 * echo, which the existing order-independence/duplicate test does not exercise. */
class WorldgenDistributionAccumulatorConfigurationTest {
    private static final NamespacedId OVERWORLD = NamespacedId.parse("minecraft:overworld");
    private static final NamespacedId PLAINS = NamespacedId.parse("minecraft:plains");
    private static final NamespacedId COPPER = NamespacedId.parse("minecraft:copper_ore");
    private static final String DIGEST = "b".repeat(64);
    private static final WorldgenAuditBounds BOUNDS = new WorldgenAuditBounds(-1, 0, -1, 0, -64, 320);

    private static WorldgenDistributionAccumulator accumulator(int yBandWidth) {
        return new WorldgenDistributionAccumulator(WorldgenAuditMode.VANILLA_BASELINE, 42L,
                OVERWORLD, DIGEST, BOUNDS, yBandWidth);
    }

    @Test
    void constructorRejectsAnInvalidConfiguration() {
        assertThrows(NullPointerException.class, () -> new WorldgenDistributionAccumulator(
                null, 1L, OVERWORLD, DIGEST, BOUNDS, 16));
        assertThrows(NullPointerException.class, () -> new WorldgenDistributionAccumulator(
                WorldgenAuditMode.VANILLA_BASELINE, 1L, null, DIGEST, BOUNDS, 16));
        assertThrows(NullPointerException.class, () -> new WorldgenDistributionAccumulator(
                WorldgenAuditMode.VANILLA_BASELINE, 1L, OVERWORLD, null, BOUNDS, 16));
        assertThrows(NullPointerException.class, () -> new WorldgenDistributionAccumulator(
                WorldgenAuditMode.VANILLA_BASELINE, 1L, OVERWORLD, DIGEST, null, 16));
        assertThrows(IllegalArgumentException.class, () -> new WorldgenDistributionAccumulator(
                WorldgenAuditMode.VANILLA_BASELINE, 1L, OVERWORLD, "A".repeat(64), BOUNDS, 16));
        assertThrows(IllegalArgumentException.class, () -> new WorldgenDistributionAccumulator(
                WorldgenAuditMode.VANILLA_BASELINE, 1L, OVERWORLD, "short", BOUNDS, 16));
        assertThrows(IllegalArgumentException.class, () -> new WorldgenDistributionAccumulator(
                WorldgenAuditMode.VANILLA_BASELINE, 1L, OVERWORLD, DIGEST, BOUNDS, 0));
        assertThrows(IllegalArgumentException.class, () -> new WorldgenDistributionAccumulator(
                WorldgenAuditMode.VANILLA_BASELINE, 1L, OVERWORLD, DIGEST, BOUNDS, -4));
    }

    @Test
    void observationsRejectNullsAndVeinsRejectNull() {
        var accumulator = accumulator(16);
        assertThrows(NullPointerException.class,
                () -> accumulator.recordOre(0, 0, 0, null, PLAINS));
        assertThrows(NullPointerException.class,
                () -> accumulator.recordOre(0, 0, 0, COPPER, null));
        assertThrows(NullPointerException.class, () -> accumulator.recordVein(null));
    }

    @Test
    void snapshotEchoesTheDeclaredConfiguration() {
        var snapshot = accumulator(16).snapshot();
        assertEquals(WorldgenDistributionSnapshot.CURRENT_SCHEMA_VERSION, snapshot.schemaVersion());
        assertEquals(WorldgenAuditMode.VANILLA_BASELINE, snapshot.mode());
        assertEquals(42L, snapshot.seed());
        assertEquals(OVERWORLD, snapshot.dimensionId());
        assertEquals(DIGEST, snapshot.configurationDigest());
        assertEquals(BOUNDS, snapshot.bounds());
        assertEquals(16, snapshot.yBandWidth());
        assertEquals(0, snapshot.observedOreBlocks());
        assertEquals(List.of(), snapshot.counts());
        assertEquals(List.of(), snapshot.veins());
    }

    @Test
    void countsGroupByTheConfiguredBandWidth() {
        var accumulator = accumulator(32);
        accumulator.recordOre(0, -1, 0, COPPER, PLAINS);
        accumulator.recordOre(0, -33, 0, COPPER, PLAINS);
        var counts = accumulator.snapshot().counts();
        assertEquals(2, counts.size());
        assertEquals(new WorldgenYBand(-64, -32), counts.get(0).yBand(),
                "counts are ordered by ascending Y band");
        assertEquals(new WorldgenYBand(-32, 0), counts.get(1).yBand());
    }
}
