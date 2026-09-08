// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class RuleMaterialAnyProfilesTest {
    @Test
    void woodPlasticRetainsVirtualPlasticMemberWithoutFlatteningIt() {
        // ANY.java145: WoodPlastic.addReRegistrationToThis(ANY.Plastic, MT.PetrifiedWood).
        MaterialId plasticGroup = MaterialId.parse("gt6modern:any/plastic");
        var group = RuleMaterialProfiles.require(plasticGroup);
        assertTrue(group.hasProperty("INVALID_MATERIAL"));
        assertTrue(group.hasProperty("UNUSED_MATERIAL"));
        assertEquals(MaterialCatalog.loadDefault().resolveLegacySymbol("MT.Plastic").orElseThrow().id(),
            group.smelting().materialId());
        assertTrue(RuleMaterialProfiles.members("WoodPlastic").stream()
            .anyMatch(profile -> profile.materialId().equals(plasticGroup)));
        assertFalse(RuleMaterialProfiles.all().containsKey(plasticGroup));
    }

    @Test
    void durabilityUsesTheMaterialQualityChainAndStealOverwrite() {
        // MT.java586 qual(2,4.0,64,0), MT.java1655 final qual(3,6.0,384,2).
        assertEquals(64, RuleMaterialProfiles.toolDurability(MaterialId.gt6Modern("copper")));
        assertEquals(384, RuleMaterialProfiles.toolDurability(MaterialId.gt6Modern("wrought_iron")));
    }
}
