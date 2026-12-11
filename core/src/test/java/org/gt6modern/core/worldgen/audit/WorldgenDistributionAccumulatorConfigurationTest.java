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
                WorldgenAuditMode.VANILLA_BASELINE, 1L, OVERWORLD, "g".repeat(64), BOUNDS, 16),
                "64 characters of lowercase non-hex must be rejected by the hex predicate");
        // and a valid lowercase-hex value of the same length must be accepted:
        new WorldgenDistributionAccumulator(WorldgenAuditMode.VANILLA_BASELINE, 1L, OVERWORLD,
                "0123456789abcdef".repeat(4), BOUNDS, 16);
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
        assertEquals(1, snapshot.schemaVersion(), "the snapshot schema version is externally fixed at 1");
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
        assertEquals(List.of(
                new WorldgenOreCount(COPPER, new WorldgenYBand(-64, -32), PLAINS, 1),
                new WorldgenOreCount(COPPER, new WorldgenYBand(-32, 0), PLAINS, 1)),
                counts, "both buckets keep their block id, biome id, band and exact count, ordered by ascending Y band");
    }
}
