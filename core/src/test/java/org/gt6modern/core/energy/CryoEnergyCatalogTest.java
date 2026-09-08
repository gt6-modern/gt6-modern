// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class CryoEnergyCatalogTest {
    @Test
    void nativeCryoKeepsItsOwnNonExplodingSizeIrrelevantFamily() {
        var cryo = CompleteEnergyCatalog.loadDefault().get(StarterEnergyTypes.CRYO);
        assertTrue(cryo.isPresent());
        assertEquals("CU", cryo.orElseThrow().legacySymbol());
        assertTrue(cryo.orElseThrow().sizeIrrelevant());
        assertFalse(cryo.orElseThrow().exploding());
        assertFalse(cryo.orElseThrow().negativeSizeAllowed());
        assertEquals("COLD", cryo.orElseThrow().amountMeaning().name());
    }
}
