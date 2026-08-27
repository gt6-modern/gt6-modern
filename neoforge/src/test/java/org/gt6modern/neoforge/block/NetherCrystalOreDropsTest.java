// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

final class NetherCrystalOreDropsTest {
    @Test void locksLegacyFortuneAndXpBounds() {
        assertEquals(2, NetherCrystalOreDrops.count(0, 0));
        assertEquals(2, NetherCrystalOreDrops.count(1, 0));
        assertEquals(5, NetherCrystalOreDrops.count(1, 3));
        assertEquals(3, NetherCrystalOreDrops.xp(0));
        assertEquals(6, NetherCrystalOreDrops.xp(3));
    }
}
