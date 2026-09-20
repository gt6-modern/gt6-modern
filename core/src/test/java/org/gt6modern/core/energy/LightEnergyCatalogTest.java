// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class LightEnergyCatalogTest {
    @Test void laserWelderEnergyRetainsBeamSizeAndFrequency() {
        // TD111-116 and 205/217/219/221; Loader_MultiTileEntities1490-1494.
        var light = CompleteEnergyCatalog.loadDefault().get(EnergyTypeId.gt6Modern("light")).orElseThrow();
        assertEquals("LU", light.legacySymbol());
        assertEquals("BEAM_STRENGTH", light.sizeMeaning().name());
        assertEquals("FREQUENCY", light.amountMeaning().name());
        assertFalse(light.sizeIrrelevant());
        assertFalse(light.negativeSizeAllowed());
        assertTrue(light.exploding());
        assertFalse(light.kinetic());
        assertFalse(light.alternating());
    }
}
