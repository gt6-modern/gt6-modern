// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link OtherNanofabRuleDefinitions} (zero test references): the Other
 * L818-894 Nanofab family, a fixed 60-row table. */
class OtherNanofabRuleDefinitionsTest {
    private static List<UniversalProcessingRecipe> all() {
        return OtherNanofabRuleDefinitions.all();
    }

    private static UniversalProcessingRecipe at(String lineSuffix) {
        return all().stream()
                .filter(recipe -> recipe.id().value().path().endsWith(lineSuffix))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing nanofab row " + lineSuffix));
    }

    @Test
    void tableHasSixtyRows() {
        assertEquals(60, all().size());
    }

    @Test
    void everyRowIsASingleInputSingleOutputNanofabRecipe() {
        for (UniversalProcessingRecipe recipe : all()) {
            assertEquals(StarterRecipeMaps.NANOFAB, recipe.recipeMapId());
            assertTrue(recipe.id().value().path().startsWith("f04/other/nanofab/source_"),
                    recipe.id().value().path());
            assertEquals(1, recipe.itemInputs().size());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(List.of(10000), recipe.outputChances());
            assertTrue(recipe.fluidInputs().isEmpty());
            assertTrue(recipe.fluidOutputs().isEmpty());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertTrue(recipe.selector() >= 0 && recipe.selector() <= 17,
                    "unexpected selector " + recipe.selector());
        }
    }

    @Test
    void firstAndLastRowsKeepTheirSelectorAndDuration() {
        UniversalProcessingRecipe first = at("source_0818");
        assertEquals(0, first.selector());
        assertEquals(64L, first.durationTicks());

        UniversalProcessingRecipe last = at("source_0894");
        assertEquals(17, last.selector());
        assertEquals(3072L, last.durationTicks());
        assertEquals(1L, last.itemOutputs().get(0).itemCount());
    }

    @Test
    void ruleIdsAreUniqueAndTheListIsImmutable() {
        Set<String> ids = new HashSet<>();
        for (UniversalProcessingRecipe recipe : all()) {
            assertTrue(ids.add(recipe.id().value().path()),
                    "duplicate recipe id: " + recipe.id().value().path());
        }
        assertFalse(ids.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> all().clear());
    }
}
