// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link RotationalPumpSnapshot} (tier-bounded RU validation) and
 * {@link RotationalPumpTier} (legacy-id mapping / RU table), no dedicated core unit test. */
class RotationalPumpSnapshotTest {
    // Literal per-tier maxima: START_THRESHOLD_RU (8192) + inputRu * 2 - 1, spelled out so a change
    // to RotationalPumpState.maximumStoredRu cannot move both the inputs and the expectation at once.
    private static final Map<RotationalPumpTier, Long> TIER_MAXIMUM = Map.of(
            RotationalPumpTier.SMALL, 8255L,
            RotationalPumpTier.MEDIUM, 8447L,
            RotationalPumpTier.LARGE, 9215L,
            RotationalPumpTier.HUGE, 12287L);

    @Test
    void everyTierAcceptsItsFullStoredRange() {
        for (RotationalPumpTier tier : RotationalPumpTier.values()) {
            long maximum = TIER_MAXIMUM.get(tier);
            new RotationalPumpSnapshot(1, tier, 0L, false, false, 0L);
            RotationalPumpSnapshot full =
                    new RotationalPumpSnapshot(1, tier, maximum, false, false, 0L);
            assertEquals(maximum, full.storedRu(), tier.name() + " accepts its pinned maximum");
        }
    }

    @Test
    void storedAboveTierMaximumIsRejected() {
        for (RotationalPumpTier tier : RotationalPumpTier.values()) {
            long over = TIER_MAXIMUM.get(tier) + 1;
            assertThrows(IllegalArgumentException.class,
                    () -> new RotationalPumpSnapshot(1, tier, over, false, false, 0L),
                    tier.name() + " rejects one unit above its pinned maximum");
        }
    }

    @Test
    void negativeStoredOrRescanAndNullTierAreRejected() {
        RotationalPumpTier tier = RotationalPumpTier.SMALL;
        assertThrows(IllegalArgumentException.class,
                () -> new RotationalPumpSnapshot(1, tier, -1L, false, false, 0L),
                "negative stored RU is rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new RotationalPumpSnapshot(1, tier, 0L, false, false, -1L),
                "negative rescan tick is rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new RotationalPumpSnapshot(1, null, 0L, false, false, 0L),
                "a null tier is rejected");
    }

    @Test
    void wrongSchemaVersionIsRejected() {
        RotationalPumpTier tier = RotationalPumpTier.SMALL;
        assertThrows(IllegalArgumentException.class,
                () -> new RotationalPumpSnapshot(0, tier, 0L, false, false, 0L),
                "schema 0 is rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new RotationalPumpSnapshot(2, tier, 0L, false, false, 0L),
                "schema 2 is rejected");
    }

    @Test
    void tiersMapLegacyIdsAndPinnedInputRu() {
        assertEquals(RotationalPumpTier.SMALL, RotationalPumpTier.forLegacyId(16001), "16001 is SMALL");
        assertEquals(RotationalPumpTier.MEDIUM, RotationalPumpTier.forLegacyId(16002), "16002 is MEDIUM");
        assertEquals(RotationalPumpTier.LARGE, RotationalPumpTier.forLegacyId(16003), "16003 is LARGE");
        assertEquals(RotationalPumpTier.HUGE, RotationalPumpTier.forLegacyId(16004), "16004 is HUGE");
        assertEquals(32L, RotationalPumpTier.SMALL.inputRu(), "SMALL input RU");
        assertEquals(128L, RotationalPumpTier.MEDIUM.inputRu(), "MEDIUM input RU");
        assertEquals(512L, RotationalPumpTier.LARGE.inputRu(), "LARGE input RU");
        assertEquals(2048L, RotationalPumpTier.HUGE.inputRu(), "HUGE input RU");
        assertThrows(IllegalArgumentException.class, () -> RotationalPumpTier.forLegacyId(9999),
                "an unknown legacy id is rejected");
    }
}
