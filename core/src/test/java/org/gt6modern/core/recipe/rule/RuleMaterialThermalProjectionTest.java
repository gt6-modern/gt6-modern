// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class RuleMaterialThermalProjectionTest {
    @Test
    void actualFormPathsPreserveFractionalAndMultipleUnits() {
        // OP155,170,186,348: literal source amounts U4, U9, 3U4, 9U.
        assertEquals(MaterialAmount.ofWholeFraction(1, 4), RuleMaterialProfiles.formAmount("dust_small"));
        assertEquals(MaterialAmount.ofWholeFraction(1, 9), RuleMaterialProfiles.formAmount("nugget"));
        assertEquals(MaterialAmount.ofWholeFraction(3, 4), RuleMaterialProfiles.formAmount("lens"));
        assertEquals(MaterialAmount.ofWholeFraction(9, 1), RuleMaterialProfiles.formAmount("block_ingot"));
    }

    @Test
    void absentOrNonQuantifiedFormsNeverBecomeOneUnit() {
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialProfiles.formAmount("form_nugget"));
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialProfiles.formAmount("not_a_form"));
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialProfiles.formAmount("armor"));
        // OP133 setOreStats(2U) sets weight=2U but amount=-1 (OreDictPrefix174-178).
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialProfiles.formAmount("ore_raw"));
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialProfiles.formAmount(""));
    }

    @Test
    void oreMultiplierFollowsFactoryAndLateOverrides() {
        // OreDictMaterial223 default byte=1;1193-1195 setter casts max(1,input) to byte.
        // MT164/165 factory=4;179 quartz=2; TECH1973 Fe=3,2005 Lapis=5.
        assertEquals(1, RuleMaterialProfiles.oreMultiplier(id("Cu")));
        assertEquals(4, RuleMaterialProfiles.oreMultiplier(id("Redstone")));
        assertEquals(2, RuleMaterialProfiles.oreMultiplier(id("MilkyQuartz")));
        assertEquals(3, RuleMaterialProfiles.oreMultiplier(id("Fe")));
        assertEquals(5, RuleMaterialProfiles.oreMultiplier(id("Lapis")));
        assertThrows(IllegalArgumentException.class,
            () -> RuleMaterialProfiles.oreMultiplier(MaterialId.gt6Modern("unknown_material")));
    }

    private static MaterialId id(String symbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol("MT." + symbol).orElseThrow().id();
    }
}
