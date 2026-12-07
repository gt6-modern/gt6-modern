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
        "3cb2b22bcaa8ce6160ca54c827d91db7cea19808c4ed5cd2266c4d5771cb5257";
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
        String canonical = recipes.stream().map(recipe -> {
            var items = new java.util.ArrayList<String>();
            for (var input : recipe.itemInputs()) items.add("I:" + input.selector() + "x" + input.itemCount());
            for (var input : recipe.fluidInputs()) items.add("F:" + input);
            for (var output : recipe.itemOutputs()) items.add("iO:" + output.itemId() + "x" + output.itemCount());
            for (var output : recipe.fluidOutputs()) items.add("fO:" + output);
            return recipe.id().value().path() + "|" + recipe.recipeMapId().value().path() + "|"
                + String.join(",", items) + "|" + recipe.durationTicks() + "|"
                + recipe.energy().energyType() + ":" + recipe.energy().unitsPerTick() + "|"
                + recipe.outputChances() + "|" + recipe.selector();
        }).sorted().collect(java.util.stream.Collectors.joining("\n"));
        byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(canonical.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte value : digest) hex.append(String.format("%02x", value));
        assertEquals(EXPECTED_ROW_COUNT, recipes.size(), "generated row count");
        assertEquals(EXPECTED_DIGEST, hex.toString(),
            "every map, input, output, quantity, duration, energy, chance and selector is locked");
    }
}
