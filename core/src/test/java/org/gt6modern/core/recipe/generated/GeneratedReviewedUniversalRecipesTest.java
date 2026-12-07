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
    private static final int EXPECTED_ROW_COUNT = 1074;
    private static final String EXPECTED_DIGEST =
        "6ef669b0f585569e41346b63f4e9a8905c948eb7e2715844e85770aa54e48344";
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

    @Test
    void everyGeneratedRowMatchesTheLockedDigest() throws Exception {
        var recipes = GeneratedReviewedUniversalRecipes.all();
        // Unambiguous, documented serialisation of every behaviour-bearing field: item inputs and
        // outputs use their full record text (selector, components, patch, material form), and the
        // row also carries specialValue, flags and the energy profile, which the previous version
        // omitted (so a noNBTChecks or energy-profile change could regress unnoticeably).
        String canonical = recipes.stream().map(recipe ->
            recipe.id().value().path()
                + "|map=" + recipe.recipeMapId().value().path()
                + "|in=" + recipe.itemInputs()
                + "|fin=" + recipe.fluidInputs()
                + "|out=" + recipe.itemOutputs()
                + "|fout=" + recipe.fluidOutputs()
                + "|chances=" + recipe.outputChances()
                + "|duration=" + recipe.durationTicks()
                + "|energy=" + recipe.energy()
                + "|special=" + recipe.specialValue()
                + "|flags=" + recipe.flags()
                + "|profile=" + recipe.energyProfile()
                + "|selector=" + recipe.selector())
            .sorted().collect(java.util.stream.Collectors.joining("\n"));
        byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(canonical.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte value : digest) hex.append(String.format("%02x", value));
        assertEquals(EXPECTED_ROW_COUNT, recipes.size(), "generated row count");
        assertEquals(EXPECTED_DIGEST, hex.toString(),
            "every map, input, output, chance, duration, energy, specialValue, flags, profile and selector is locked");
    }
}
