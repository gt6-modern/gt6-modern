// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class BarrelThermalParityTest {
    @Test
    void existingInvarAndStainlessDrumsUsePinnedRecursiveMaterialTemperatures() {
        // MT1655 WroughtIron=1811+200; MT1754 Invar=floor((2*2011+1728)/3)=1916.
        // MT1759 StainlessSteel=floor((4*2011+3*1916+2180+1519)/9)=1943.
        // Base08Barrel uses floor(materialMelting*1.25), not the simplified legacy fluid helper.
        assertEquals(2395, BronzeDrumDefinition.INVAR.maximumTemperatureKelvin());
        assertEquals(2428, BronzeDrumDefinition.STAINLESS_STEEL.maximumTemperatureKelvin());
        assertTrue(BronzeDrumDefinition.INVAR.allows(
            new BronzeDrumDefinition.FluidProperties(false, false, false, false, 2394)));
        assertFalse(BronzeDrumDefinition.INVAR.allows(
            new BronzeDrumDefinition.FluidProperties(false, false, false, false, 2395)));
    }
}
