// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FurnaceMirrorRuleCatalog;
import org.junit.jupiter.api.Test;

class FurnaceClayRulesTest {
    @Test
    void brownClayExceptionPreservesSevenNonIngotFormsWithoutRequiringFurnaceProperty() {
        var brown = MaterialId.gt6Modern("clay_brown");
        var ceramic = MaterialId.gt6Modern("ceramic");
        var rules = FurnaceMirrorRuleCatalog.all();
        for (String form : List.of("dust", "dust_small", "dust_tiny", "dust_div72",
                "plate", "plate_tiny", "plate_curved")) {
            var matches = rules.stream().filter(rule -> rule.inputMaterial().equals(brown)
                && rule.inputForm().equals(form)).toList();
            assertTrue(!matches.isEmpty(), "Furnace169-175 explicit ANY.Clay firing missing: " + form);
            assertEquals(1, matches.size(), "Explicit firing must not conflict with a generic listener recipe");
            var result = matches.getFirst();
            assertEquals(ceramic, result.outputMaterial());
            assertEquals(form, result.outputForm());
            assertEquals(1, result.outputCount());
            assertEquals(0, result.experience());
        }
    }
}
