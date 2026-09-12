// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FurnaceMirrorRuleCatalog;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialTarget;
import org.junit.jupiter.api.Test;

class FurnaceMirrorRuleCatalogTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    private static final MaterialId TIN = MaterialId.gt6Modern("tin");

    @Test
    void sharedDustItemsKeepTheirMaterialAndExactWholeUnit() {
        var rules = FurnaceMirrorRuleCatalog.listeners(CompleteContentCatalog.loadDefault(), Map.of(
            COPPER, profile(COPPER, COPPER, 1, Set.of("FURNACE")),
            TIN, profile(TIN, TIN, 1, Set.of("FURNACE"))));
        for (MaterialId material : Set.of(COPPER, TIN)) {
            var rule = rules.stream().filter(r -> r.inputMaterial().equals(material)
                && r.inputForm().equals("dust")).findFirst().orElseThrow();
            assertEquals(material, rule.outputMaterial());
            assertEquals("ingot", rule.outputForm());
            assertEquals(1, rule.outputCount());
            assertEquals(0, rule.experience());
        }
    }

    @Test
    void smeltingTargetIsFollowedInsteadOfAssumingSameMaterial() {
        var rules = FurnaceMirrorRuleCatalog.listeners(CompleteContentCatalog.loadDefault(), Map.of(
            COPPER, profile(COPPER, TIN, 2, Set.of("FURNACE")),
            TIN, profile(TIN, TIN, 1, Set.of("FURNACE"))));
        var rule = rules.stream().filter(r -> r.inputMaterial().equals(COPPER)
            && r.inputForm().equals("dust")).findFirst().orElseThrow();
        assertEquals(TIN, rule.outputMaterial());
        assertEquals("ingot", rule.outputForm());
        assertEquals(2, rule.outputCount());
    }

    @Test
    void unusedAndNonFurnaceMaterialsNeverCreateMirrors() {
        for (Set<String> properties : java.util.List.of(Set.<String>of(),
            Set.of("FURNACE", "UNUSED_MATERIAL"))) {
            assertTrue(FurnaceMirrorRuleCatalog.listeners(CompleteContentCatalog.loadDefault(),
                Map.of(COPPER, profile(COPPER, COPPER, 1, properties))).isEmpty());
        }
    }

    private static RuleMaterialProfile profile(MaterialId material, MaterialId smelted,
                                                int ratio, Set<String> properties) {
        var self = new RuleMaterialTarget(material, MaterialAmount.ONE_WHOLE);
        return new RuleMaterialProfile(material, 2, 1300, 2800, 8.0, properties,
            self, self, new RuleMaterialTarget(smelted, MaterialAmount.ONE_WHOLE.times(ratio)), self);
    }
}
