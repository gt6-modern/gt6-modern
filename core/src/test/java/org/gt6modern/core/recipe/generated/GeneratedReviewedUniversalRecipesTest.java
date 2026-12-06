// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.generated;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.junit.jupiter.api.Test;

/** Consumer coverage for {@link GeneratedReviewedUniversalRecipes} (zero test references): the
 * reviewed universal rows are generated data, so the test pins their structural invariants and
 * id uniqueness. Those are exactly what a generator regression would break silently (a
 * duplicate id would drop a recipe at registration time). */
class GeneratedReviewedUniversalRecipesTest {
    @Test
    void everyGeneratedRecipeHasAUniqueId() {
        List<UniversalProcessingRecipe> recipes = GeneratedReviewedUniversalRecipes.all();
        assertFalse(recipes.isEmpty());
        Set<String> ids = new HashSet<>();
        for (UniversalProcessingRecipe recipe : recipes) {
            assertTrue(ids.add(recipe.id().value().path()),
                    "duplicate generated recipe id: " + recipe.id().value().path());
        }
        assertEquals(recipes.size(), ids.size());
    }

    @Test
    void everyGeneratedRecipeKeepsAnInputAndOutput() {
        for (UniversalProcessingRecipe recipe : GeneratedReviewedUniversalRecipes.all()) {
            assertFalse(recipe.recipeMapId().value().path().isBlank(), recipe.id().value().path());
            assertTrue(!recipe.itemInputs().isEmpty() || !recipe.fluidInputs().isEmpty(),
                    "no input: " + recipe.id().value().path());
            assertTrue(!recipe.itemOutputs().isEmpty() || !recipe.fluidOutputs().isEmpty(),
                    "no output: " + recipe.id().value().path());
            assertTrue(recipe.durationTicks() >= 0, recipe.id().value().path());
        }
    }

    @Test
    void generatedListIsImmutable() {
        assertThrows(UnsupportedOperationException.class,
                () -> GeneratedReviewedUniversalRecipes.all().clear());
    }
}
