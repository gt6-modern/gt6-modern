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

/** Direct coverage for {@link GenerifyingRuleDefinitions} (zero test references): the
 * Handlers731-735 generifier rows, which iterate the full material catalog and map each
 * simplifiable material to its direct final target. The row set is catalog-derived, so this
 * pins the row contract and uniqueness instead of a brittle hard-coded count. */
class GenerifyingRuleDefinitionsTest {
    private static List<GenerifyingRuleDefinitions.SourceRule> all() {
        return GenerifyingRuleDefinitions.all();
    }

    @Test
    void everyRowTargetsTheGenerifierWithHandler734Provenance() {
        List<GenerifyingRuleDefinitions.SourceRule> rules = all();
        assertFalse(rules.isEmpty(), "the catalog has simplifiable materials");
        for (GenerifyingRuleDefinitions.SourceRule rule : rules) {
            assertEquals(734, rule.sourceLine());
            assertEquals("RM.Generifier.add", rule.legacySymbol());
            assertEquals("new And(SIMPLIFIABLE, ingotHot.NOT)", rule.conditionSource());
            assertTrue(rule.sourceEntryKey().contains("#L734#RM.Generifier.add@"));
            MaterialRecipeRule template = rule.template();
            assertEquals("generifier", template.map().value().path());
            assertTrue(template.idPrefix().value().path().startsWith("forming/handlers_734/"),
                    template.idPrefix().value().path());
            assertTrue(template.additionalInputs().isEmpty());
            assertTrue(template.fluidInputsPerUnit().isEmpty());
            assertTrue(template.fluidOutputsPerUnit().isEmpty());
            assertEquals(1L, template.durationPerUnit());
            assertEquals(0L, template.energy().unitsPerTick());
        }
    }

    @Test
    void eachMaterialMapsToADifferentTargetOnce() {
        List<GenerifyingRuleDefinitions.SourceRule> rules = all();
        Set<String> prefixes = new HashSet<>();
        Set<org.gt6modern.core.material.MaterialId> targets = new HashSet<>();
        for (GenerifyingRuleDefinitions.SourceRule rule : rules) {
            MaterialRecipeRule template = rule.template();
            assertNotEquals(template.inputMaterial(), template.outputMaterial(),
                    "a material must not generify to itself: " + template.inputMaterial());
            assertTrue(prefixes.add(template.idPrefix().value().path()),
                    "duplicate rule id: " + template.idPrefix().value().path());
            assertTrue(targets.add(template.inputMaterial()),
                    "duplicate input material: " + template.inputMaterial());
        }
        assertEquals(rules.size(), prefixes.size());
        assertEquals(rules.size(), targets.size());
    }

    @Test
    void rowListIsImmutable() {
        assertThrows(UnsupportedOperationException.class, () -> all().clear());
    }
}
