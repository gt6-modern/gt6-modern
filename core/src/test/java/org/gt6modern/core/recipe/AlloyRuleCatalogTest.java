// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.AlloyRuleCatalog;
import org.junit.jupiter.api.Test;

class AlloyRuleCatalogTest {
    @Test
    void bronzePreservesThreeCopperAndOneTinUndividedWholeUnits() {
        var bronze = AlloyRuleCatalog.all().stream()
            .filter(rule -> rule.product().equals(MaterialId.gt6Modern("bronze")))
            .findFirst().orElseThrow();
        assertEquals(4, bronze.commonDivider());
        assertEquals(List.of(component("copper", 3), component("tin", 1)), bronze.undividedComponents());
    }

    @Test
    void additionalAnnealedCopperRecipeIsNotLostBehindPrimaryComposition() {
        assertTrue(AlloyRuleCatalog.all().stream().anyMatch(rule ->
            rule.product().equals(MaterialId.gt6Modern("bronze")) && rule.commonDivider() == 4
            && rule.undividedComponents().equals(List.of(component("annealed_copper", 3), component("tin", 1)))));
    }

    @Test
    void sourceCandidateOrderSurvivesRuntimeLoading() {
        var rows = AlloyRuleCatalog.sourceRules();
        assertTrue(rows.size() > 90, "Declaration-only catalog omits MT.init alloy recipes");
        var loopRows = rows.stream().filter(row -> row.sourceLine() == 3352 || row.sourceLine() == 3353).toList();
        assertEquals(12, loopRows.size());
        for (int index = 0; index < loopRows.size(); index += 2) {
            assertEquals(3352, loopRows.get(index).sourceLine());
            assertEquals(3353, loopRows.get(index + 1).sourceLine());
            assertEquals(loopRows.get(index).rule().undividedComponents().getLast().materialId(),
                loopRows.get(index + 1).rule().undividedComponents().getLast().materialId());
        }
        assertEquals(rows.stream().map(AlloyRuleCatalog.SourceRule::rule).toList(), AlloyRuleCatalog.all());
    }

    private static AlloyRuleCatalog.Component component(String material, long wholeUnits) {
        return new AlloyRuleCatalog.Component(MaterialId.gt6Modern(material),
            MaterialAmount.ONE_WHOLE.times(wholeUnits));
    }
}
