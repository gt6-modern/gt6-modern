// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link MaterialBathRuleDefinitions} (zero test references): the Handlers661-728
 * Bath rows. The row set is catalog/fluid-derived (Mana rows appear only when the real fluid exists),
 * so the test pins the row contract, provenance line ranges and the fluid-input shape (one source
 * fluid in, no fluid outputs). */
class MaterialBathRuleDefinitionsTest {
    private static List<MaterialTransformationRuleDefinitions.SourceRule> all() {
        return MaterialBathRuleDefinitions.all();
    }

    private static boolean isPinnedBathLine(int line) {
        return line >= 661 && line <= 669 // wood treatment oils + fish/whale oil
            || line >= 680 && line <= 690 // mana rows (conditional) + astral family
            || Set.of(692, 694, 695, 696).contains(line) // midasium / holy-water rows
            || line >= 698 && line <= 709 // fiery pairs (L and L+1)
            || line >= 715 && line <= 718 // gilded iron + fiery iron
            || line >= 722 && line <= 725 // galvanized steel + fiery steel
            || line == 728; // netherized diamond
    }

    @Test
    void rowsUseTheBathTemplateContract() {
        List<MaterialTransformationRuleDefinitions.SourceRule> rules = all();
        assertFalse(rules.isEmpty(), "at least the unconditional wood rows exist");
        for (MaterialTransformationRuleDefinitions.SourceRule rule : rules) {
            assertTrue(isPinnedBathLine(rule.sourceLine()), "unexpected bath line " + rule.sourceLine());
            assertEquals("RM.Bath.add", rule.legacySymbol());
            MaterialRecipeRule template = rule.template();
            assertEquals("bath", template.map().value().path());
            assertEquals(144L, template.durationPerUnit());
            assertEquals(0L, template.energy().unitsPerTick());
            assertTrue(template.additionalInputs().isEmpty());
            assertTrue(template.fluidOutputsPerUnit().isEmpty());
            assertEquals(1, template.fluidInputsPerUnit().size(),
                    "L" + rule.sourceLine() + " must consume exactly the source fluid");
            assertNotEquals(template.inputMaterial(), template.outputMaterial(),
                    "bath must transform the material: L" + rule.sourceLine());
        }
    }

    @Test
    void ruleIdsAreUniqueAndTheListIsImmutable() {
        Set<String> ids = new HashSet<>();
        for (MaterialTransformationRuleDefinitions.SourceRule rule : all()) {
            assertTrue(ids.add(rule.template().idPrefix().value().path()),
                    "duplicate bath rule id: " + rule.template().idPrefix().value().path());
        }
        assertThrows(UnsupportedOperationException.class, () -> all().clear());
    }
}
