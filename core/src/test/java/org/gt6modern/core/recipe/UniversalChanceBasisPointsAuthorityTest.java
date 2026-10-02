// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * P12-E02 S3: the 10000-basis-point chance ceiling has exactly one authority, and both recipe models
 * resolve the shared basis-point values the same way.
 *
 * <p>Scope: the models agree on the default fill, on the guaranteed value and on the rejection
 * bound. They deliberately do <em>not</em> agree on a stored {@code 0} - the legacy model normalises
 * it to guaranteed while the universal model treats it as never produced - and that divergence
 * predates this slice, so it is reported rather than locked in here.
 */
class UniversalChanceBasisPointsAuthorityTest {
    private static final Path UNIVERSAL_SOURCE = Path.of(
        "core/src/main/java/org/gt6modern/core/recipe/UniversalProcessingRecipe.java");
    private static final Pattern UNDERSCORED_LITERAL =
        Pattern.compile("(?<![0-9A-Za-z_])10_000(?![0-9A-Za-z_])");
    private static final Pattern PLAIN_LITERAL =
        Pattern.compile("(?<![0-9A-Za-z_])10000(?![0-9A-Za-z_])");
    private static final NamespacedId COPPER = NamespacedId.parse("gt6modern:copper_ore");

    @Test
    void universalRecipeSourceCarriesNoBareBasisPointLiteral() throws Exception {
        String source = Files.readString(repoFile());
        String code = source
            .replaceAll("(?s)/\\*.*?\\*/", "")
            .replaceAll("//[^\\n]*", "");

        assertFalse(UNDERSCORED_LITERAL.matcher(code).find(),
            "UniversalProcessingRecipe still spells the chance ceiling as 10_000");
        assertFalse(PLAIN_LITERAL.matcher(code).find(),
            "UniversalProcessingRecipe still spells the chance ceiling as 10000");
        assertTrue(code.contains("ProcessingRecipe.MAX_CHANCE_BASIS_POINTS"),
            "UniversalProcessingRecipe must reference the shared chance authority");
    }

    @Test
    void bothModelsShareOneChanceAuthorityForDefaultGuaranteedAndRejectedValues() {
        assertEquals(10000, ProcessingRecipe.MAX_CHANCE_BASIS_POINTS);

        // Unset chances mean "every output guaranteed" on both models.
        assertEquals(List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS),
            universalRecipe(null).outputChances());
        assertEquals(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS,
            legacyRecipe(null).outputChanceBasisPoints(0));

        // The authority value itself is accepted and stays guaranteed on both models.
        assertEquals(List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS),
            universalRecipe(List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS)).outputChances());
        assertEquals(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS,
            legacyRecipe(List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS)).outputChanceBasisPoints(0));

        // One step above the authority is rejected by both models.
        assertThrows(IllegalArgumentException.class,
            () -> universalRecipe(List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS + 1)));
        assertThrows(IllegalArgumentException.class,
            () -> legacyRecipe(List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS + 1)));
    }

    /** The shared bound also drives the universal default fill for multi-output recipes. */
    @Test
    void universalDefaultFillUsesTheSharedAuthorityForEveryOutput() {
        var recipe = universalRecipe(null, 3);
        assertEquals(List.of(
            ProcessingRecipe.MAX_CHANCE_BASIS_POINTS,
            ProcessingRecipe.MAX_CHANCE_BASIS_POINTS,
            ProcessingRecipe.MAX_CHANCE_BASIS_POINTS), recipe.outputChances());
    }

    private static Path repoFile() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            Path candidate = current.resolve(UNIVERSAL_SOURCE);
            if (Files.isRegularFile(candidate)) return candidate;
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate " + UNIVERSAL_SOURCE);
    }

    private static UniversalProcessingRecipe universalRecipe(List<Integer> chances) {
        return universalRecipe(chances, 1);
    }

    private static UniversalProcessingRecipe universalRecipe(List<Integer> chances, int outputs) {
        var ingredients = List.of(new RecipeIngredient(
            new RecipeItemSelector.Item(COPPER, Map.of()), 1));
        var stacks = new java.util.ArrayList<RecipeItemStack>();
        for (int index = 0; index < outputs; index++) {
            stacks.add(stack(NamespacedId.parse("gt6modern:copper_dust_" + index)));
        }
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("e02s3/authority"),
            StarterRecipeMaps.CRUSHER, ingredients, stacks, chances, List.of(), List.of(), 1,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 1), 0, RecipeFlags.LEGACY_DEFAULTS);
    }

    private static ProcessingRecipe legacyRecipe(List<Integer> chances) {
        MaterialFormStack input = StarterProcessingRecipes.COPPER_ORE.input();
        MaterialFormStack output = StarterProcessingRecipes.COPPER_ORE.outputs().getFirst();
        return ProcessingRecipe.generalized(RecipeId.gt6Modern("e02s3/authority_legacy"),
            StarterRecipeMaps.CRUSHER, List.of(new RecipeItemInput(input.variant(), 1)),
            List.of(output), chances, List.of(), List.of(), 1,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 1), 0, RecipeFlags.LEGACY_DEFAULTS);
    }

    private static RecipeItemStack stack(NamespacedId id) {
        return new RecipeItemStack(id, 1, Set.of(), Map.of(), RecipeComponentPatch.EMPTY,
            Optional.empty());
    }
}
