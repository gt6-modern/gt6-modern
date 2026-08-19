// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OreVeinId;
import org.junit.jupiter.api.Test;

class WorldgenDistributionAccumulatorTest {
    private static final NamespacedId OVERWORLD = NamespacedId.parse(
        "minecraft:overworld"
    );
    private static final NamespacedId PLAINS = NamespacedId.parse("minecraft:plains");
    private static final NamespacedId COPPER = NamespacedId.parse("minecraft:copper_ore");
    private static final String CONFIGURATION_DIGEST = "a".repeat(64);
    private static final WorldgenAuditBounds BOUNDS = new WorldgenAuditBounds(
        -1,
        0,
        -1,
        0,
        -64,
        320
    );

    @Test
    void digestAndCountsDoNotDependOnObservationOrder() {
        WorldgenDistributionAccumulator forward = accumulator(
            WorldgenAuditMode.VANILLA_BASELINE
        );
        WorldgenDistributionAccumulator reversed = accumulator(
            WorldgenAuditMode.VANILLA_BASELINE
        );

        forward.recordOre(-1, -33, -1, COPPER, PLAINS);
        forward.recordOre(0, -32, 0, COPPER, PLAINS);
        reversed.recordOre(0, -32, 0, COPPER, PLAINS);
        reversed.recordOre(-1, -33, -1, COPPER, PLAINS);

        WorldgenDistributionSnapshot first = forward.snapshot();
        WorldgenDistributionSnapshot second = reversed.snapshot();
        assertEquals(first.deterministicDigest(), second.deterministicDigest());
        assertEquals(first.counts(), second.counts());
        assertEquals(2, first.observedOreBlocks());
        assertEquals(List.of(
            new WorldgenOreCount(
                COPPER,
                new WorldgenYBand(-64, -32),
                PLAINS,
                1
            ),
            new WorldgenOreCount(
                COPPER,
                new WorldgenYBand(-32, 0),
                PLAINS,
                1
            )
        ), first.counts());
    }

    @Test
    void boundsAndDuplicatePositionsFailClosed() {
        WorldgenDistributionAccumulator accumulator = accumulator(
            WorldgenAuditMode.VANILLA_BASELINE
        );
        accumulator.recordOre(0, 0, 0, COPPER, PLAINS);

        assertThrows(
            IllegalArgumentException.class,
            () -> accumulator.recordOre(0, 0, 0, COPPER, PLAINS)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> accumulator.recordOre(16, 0, 0, COPPER, PLAINS)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> accumulator.recordOre(0, -65, 0, COPPER, PLAINS)
        );
    }

    @Test
    void veinIdentityAlsoParticipatesInTheDeterministicDigest() {
        WorldgenDistributionAccumulator withoutVein = accumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        WorldgenDistributionAccumulator withVein = accumulator(
            WorldgenAuditMode.GT6_REPLACEMENT
        );
        NamespacedId gt6Copper = NamespacedId.parse("gt6modern:copper_ore");
        withoutVein.recordOre(0, 0, 0, gt6Copper, PLAINS);
        withVein.recordOre(0, 0, 0, gt6Copper, PLAINS);
        withVein.recordVein(new WorldgenVeinIdentity(
            0,
            0,
            OreVeinId.gt6Modern("test_copper"),
            42L
        ));

        assertTrue(
            !withoutVein.snapshot().deterministicDigest().equals(
                withVein.snapshot().deterministicDigest()
            )
        );
    }

    private static WorldgenDistributionAccumulator accumulator(WorldgenAuditMode mode) {
        return new WorldgenDistributionAccumulator(
            mode,
            602_214_076_000L,
            OVERWORLD,
            CONFIGURATION_DIGEST,
            BOUNDS,
            32
        );
    }
}
