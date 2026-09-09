// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class IgnisEnergyCatalogTest {
    @Test void ignisRemainsMillivisAndNotHeatOrElectricity() {
        // TD185-186: 1 unit is milliVis; TD205/217/219/221 determine packet flags.
        var ignis=CompleteEnergyCatalog.loadDefault().get(EnergyTypeId.gt6Modern("vis_ignis")).orElseThrow();
        assertEquals("VIS_IGNIS",ignis.legacySymbol());
        assertEquals("MILLI_VIS",ignis.amountMeaning().name());
        assertEquals(EnergySizeMeaning.IRRELEVANT,ignis.sizeMeaning());
        assertTrue(ignis.sizeIrrelevant());
        assertFalse(ignis.negativeSizeAllowed());
        assertFalse(ignis.exploding());
        assertFalse(ignis.kinetic());
        assertFalse(ignis.alternating());
    }
}
