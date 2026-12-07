// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link RotationalPumpSnapshot} (tier-bounded RU validation) and
 * {@link RotationalPumpTier} (legacy-id mapping / RU table), no dedicated core unit test. */
class RotationalPumpSnapshotTest {
    @Test
    void everyTierAcceptsItsFullStoredRange() {
        for (RotationalPumpTier tier : RotationalPumpTier.values()) {
            long maximum = RotationalPumpState.maximumStoredRu(tier);
            new RotationalPumpSnapshot(1, tier, 0L, false, false, 0L);
            RotationalPumpSnapshot full =
                    new RotationalPumpSnapshot(1, tier, maximum, false, false, 0L);
            assertEquals(maximum, full.storedRu(), tier.name());
        }
    }

    @Test
    void storedAboveTierMaximumIsRejected() {
        for (RotationalPumpTier tier : RotationalPumpTier.values()) {
            long over = RotationalPumpState.maximumStoredRu(tier) + 1;
            assertThrows(IllegalArgumentException.class,
                    () -> new RotationalPumpSnapshot(1, tier, over, false, false, 0L), tier.name());
        }
    }

    @Test
    void negativeStoredOrRescanAndNullTierAreRejected() {
        RotationalPumpTier tier = RotationalPumpTier.SMALL;
        assertThrows(IllegalArgumentException.class,
                () -> new RotationalPumpSnapshot(1, tier, -1L, false, false, 0L));
        assertThrows(IllegalArgumentException.class,
                () -> new RotationalPumpSnapshot(1, tier, 0L, false, false, -1L));
        assertThrows(IllegalArgumentException.class,
                () -> new RotationalPumpSnapshot(1, null, 0L, false, false, 0L));
    }

    @Test
    void wrongSchemaVersionIsRejected() {
        RotationalPumpTier tier = RotationalPumpTier.SMALL;
        assertThrows(IllegalArgumentException.class,
                () -> new RotationalPumpSnapshot(0, tier, 0L, false, false, 0L));
        assertThrows(IllegalArgumentException.class,
                () -> new RotationalPumpSnapshot(2, tier, 0L, false, false, 0L));
    }

    @Test
    void tiersMapLegacyIdsAndPinnedInputRu() {
        assertEquals(RotationalPumpTier.SMALL, RotationalPumpTier.forLegacyId(16001));
        assertEquals(RotationalPumpTier.MEDIUM, RotationalPumpTier.forLegacyId(16002));
        assertEquals(RotationalPumpTier.LARGE, RotationalPumpTier.forLegacyId(16003));
        assertEquals(RotationalPumpTier.HUGE, RotationalPumpTier.forLegacyId(16004));
        assertEquals(32L, RotationalPumpTier.SMALL.inputRu());
        assertEquals(128L, RotationalPumpTier.MEDIUM.inputRu());
        assertEquals(512L, RotationalPumpTier.LARGE.inputRu());
        assertEquals(2048L, RotationalPumpTier.HUGE.inputRu());
        assertThrows(IllegalArgumentException.class, () -> RotationalPumpTier.forLegacyId(9999));
    }
}
