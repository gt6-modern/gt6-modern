// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class RuleMaterialProfilesTest {
    @Test
    void copperFactoryAndQualityChainSupplyExecutableFormingCosts() {
        var copper = RuleMaterialProfiles.require(MaterialId.gt6Modern("copper"));
        // MT.java418,586 and OreDictMaterial.qual894: final fourth argument is quality.
        assertEquals(0, copper.toolQuality());
        assertEquals(1357, copper.meltingPointKelvin());
        assertTrue(copper.hasProperty("SOFT"));
        assertTrue(copper.hasProperty("SMITHABLE"));
        assertEquals(MaterialId.gt6Modern("copper"), copper.forging().materialId());
        assertEquals(MaterialAmount.ONE_WHOLE, copper.forging().amount());
        assertEquals(995.55555456, copper.weight(MaterialAmount.ONE_WHOLE), 0.0000001);
    }

    @Test
    void nestedAlloyConfigurationUsesLegacyIntermediateTruncation() {
        // MT: WroughtIron heat Fe+200; Invar=(2*2011+1728)/3 ->1916;
        // Stainless=(4*2011+3*1916+2180+1519)/9 ->1943. No final-only rounding.
        assertEquals(2011, RuleMaterialProfiles.require(
            MaterialId.gt6Modern("wrought_iron")).meltingPointKelvin());
        assertEquals(1916, RuleMaterialProfiles.require(
            MaterialId.gt6Modern("invar")).meltingPointKelvin());
        assertEquals(1943, RuleMaterialProfiles.require(
            MaterialId.gt6Modern("stainless_steel")).meltingPointKelvin());
    }
}
