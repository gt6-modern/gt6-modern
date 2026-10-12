// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class BottleCrateStateTest {
    @Test void allNineWorldAlignedCellsAndExactSourceBoundaries() {
        double[] centers = {3.0 / 16, 8.0 / 16, 13.0 / 16};
        for (int z = 0; z < 3; z++) for (int x = 0; x < 3; x++) {
            assertEquals(x + 3 * z, BottleCrateState.slotAt(centers[x], centers[z]));
        }
        assertEquals(0, BottleCrateState.slotAt(Math.nextDown(5.5 / 16), 0));
        assertEquals(1, BottleCrateState.slotAt(5.5 / 16, 0));
        assertEquals(1, BottleCrateState.slotAt(Math.nextDown(10.5 / 16), 0));
        assertEquals(2, BottleCrateState.slotAt(10.5 / 16, 0));
        assertEquals(8, BottleCrateState.slotAt(1, 1));
        assertEquals(-1, BottleCrateState.slotAt(Double.NaN, 0));
        assertEquals(-1, BottleCrateState.slotAt(0, Double.POSITIVE_INFINITY));
        assertEquals(-1, BottleCrateState.slotAt(-0.001, 0));
        assertEquals(-1, BottleCrateState.slotAt(0, 1.001));
    }

    @Test void preservesOldOakIdentityWithoutTreatingMetalTemplateAsWood() {
        var catalog = MachineCatalog.loadDefault();
        var oak = catalog.entries().stream().filter(entry -> entry.legacyId() == 8700).findFirst().orElseThrow();
        var metal = catalog.entries().stream().filter(entry -> entry.legacyId() == 8600).findFirst().orElseThrow();
        assertEquals("gt6modern:machine/storage_item/8700229", BottleCrateState.variant(oak).orElseThrow().machineId());
        assertTrue(BottleCrateState.variant(metal).isEmpty());
        assertEquals(6, BottleCrateState.WOODS.stream().map(BottleCrateState.Wood::machineId).distinct().count());
        assertEquals(10.0 / 16, BottleCrateState.COLLISION_HEIGHT);
        assertEquals(6.0 / 16, BottleCrateState.SELECTION_HEIGHT);
    }
}
