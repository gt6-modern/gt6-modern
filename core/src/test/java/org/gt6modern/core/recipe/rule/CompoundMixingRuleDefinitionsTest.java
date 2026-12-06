// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CompoundMixingRuleDefinitions} (zero test references): the Other53-105
 * compound-mixing family. Construction groups equal ratios, so ids are the sole per-call identity;
 * the test pins that identity, ordering and the two-input mixer shape. */
class CompoundMixingRuleDefinitionsTest {
    private static List<UniversalProcessingRecipe> all() {
        return CompoundMixingRuleDefinitions.all();
    }

    private static UniversalProcessingRecipe at(String lineSuffix) {
        return all().stream()
                .filter(recipe -> recipe.id().value().path().endsWith(lineSuffix))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing compound row " + lineSuffix));
    }

    @Test
    void everyRowIsASortedUniqueTwoInputMixer() {
        List<UniversalProcessingRecipe> recipes = all();
        assertFalse(recipes.isEmpty());
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < recipes.size(); i++) {
            UniversalProcessingRecipe recipe = recipes.get(i);
            if (i > 0) {
                assertTrue(recipes.get(i - 1).id().value().path()
                        .compareTo(recipe.id().value().path()) < 0,
                        "rows must be sorted by recipe id");
            }
            assertTrue(ids.add(recipe.id().value().path()),
                    "duplicate recipe id: " + recipe.id().value().path());
            assertTrue(recipe.id().value().path().startsWith("f04/other/source_"),
                    recipe.id().value().path());
            assertEquals("mixer", recipe.recipeMapId().value().path());
            assertEquals(2, recipe.itemInputs().size());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(List.of(10000), recipe.outputChances());
            assertTrue(recipe.fluidInputs().isEmpty());
            assertTrue(recipe.fluidOutputs().isEmpty());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertTrue(recipe.durationTicks() > 0, recipe.id().value().path());
            assertTrue(recipe.itemOutputs().get(0).itemCount() > 0);
        }
    }

    @Test
    void sourceLinesKeepTheirDurations() {
        assertEquals(64L, at("source_0053").durationTicks());
        assertEquals(16L, at("source_0062").durationTicks());
        assertEquals(80L, at("source_0056").durationTicks());
    }

    @Test
    void rowListIsImmutable() {
        assertThrows(UnsupportedOperationException.class, () -> all().clear());
    }
}
