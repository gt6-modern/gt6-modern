// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.material.MaterialCatalogEntry;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link GenerifyingRuleDefinitions}: the Handlers731-735 generifier rows,
 * which iterate the full material catalog and map each simplifiable material to its direct final
 * target. The row set is catalog-derived, so the exact input-to-target map is derived independently
 * here and compared as a whole instead of pinning a brittle hard-coded count. */
class GenerifyingRuleDefinitionsTest {
    private static List<GenerifyingRuleDefinitions.SourceRule> all() {
        return GenerifyingRuleDefinitions.all();
    }

    private static FormCatalogEntry form(String path, Set<String> legacyTags) {
        return new FormCatalogEntry(path, path, true, "ingot", "ingot", "ingot", "rule", "U", 64,
                ContentKind.ITEM, legacyTags, "source/test#L1");
    }

    @Test
    void provenanceIsTheExactPinnedLegacyCall() {
        String expectedKey = "source/" + FormingRuleCatalog.LEGACY_SOURCE + "#L735#RM.Generifier.add@"
                + FormingRuleCatalog.LEGACY_COMMIT;
        List<GenerifyingRuleDefinitions.SourceRule> rules = all();
        assertFalse(rules.isEmpty(), "the catalog has simplifiable materials");
        for (GenerifyingRuleDefinitions.SourceRule rule : rules) {
            // Loader_Recipes_Handlers.java:735 is the RM.Generifier.add call; 734 is the enclosing if.
            assertEquals(735, rule.sourceLine());
            assertEquals("RM.Generifier.add", rule.legacySymbol());
            assertEquals(expectedKey, rule.sourceEntryKey());
            assertEquals("new And(SIMPLIFIABLE, ingotHot.NOT)", rule.conditionSource());
            MaterialRecipeRule template = rule.template();
            assertEquals("generifier", template.map().value().path());
            assertEquals("forming/handlers_735/" + template.inputMaterial().value().path(),
                    template.idPrefix().value().path());
            assertTrue(template.additionalInputs().isEmpty());
            assertTrue(template.fluidInputsPerUnit().isEmpty());
            assertTrue(template.fluidOutputsPerUnit().isEmpty());
            assertEquals(1L, template.durationPerUnit());
            assertEquals(0L, template.energy().unitsPerTick());
        }
    }

    @Test
    void rowSetEqualsTheIndependentlyDerivedCatalogTargetMap() {
        Map<MaterialId, MaterialId> expected = new LinkedHashMap<>();
        for (MaterialCatalogEntry material : MaterialCatalog.loadDefault().entries()) {
            // MT52-55: these factory labels all create(-1), hence never enter the array.
            if (Set.of("tier", "unused", "deprecated", "invalid").contains(material.factory())) continue;
            // OreDictMaterial143/326: only valid numeric IDs are placed in MATERIAL_ARRAY.
            int sourceId = Integer.parseInt(material.legacyId());
            if (sourceId < 0 || sourceId >= 32767) continue;
            MaterialId target = RuleMaterialProfiles.generifying(material.id());
            if (target.equals(material.id())) continue;
            expected.put(material.id(), target);
        }
        Map<MaterialId, MaterialId> actual = new LinkedHashMap<>();
        for (GenerifyingRuleDefinitions.SourceRule rule : all()) {
            assertTrue(actual.put(rule.template().inputMaterial(), rule.template().outputMaterial()) == null,
                    "duplicate input material: " + rule.template().inputMaterial());
        }
        assertEquals(expected, actual, "every catalog material maps to exactly its derived target");
        assertEquals(expected.size(), all().size());
    }

    @Test
    void conditionAcceptsSimplifiableNonHotFormsOnly() {
        var template = all().get(0).template();
        assertTrue(template.condition().test(form("ingot", Set.of("SIMPLIFIABLE"))),
                "a simplifiable non-hot form is accepted");
        assertFalse(template.condition().test(form("ingot_hot", Set.of("SIMPLIFIABLE"))),
                "ingot_hot is excluded even when simplifiable");
        assertFalse(template.condition().test(form("ingot", Set.of())),
                "a non-simplifiable form is rejected");
    }

    @Test
    void rowListIsImmutable() {
        assertThrows(UnsupportedOperationException.class, () -> all().clear());
    }
}
