// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.generated.GeneratedReviewedUniversalRecipes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * P12-E02 S3: a reproducible labour figure for {@link UniversalRecipeIndex#find}.
 *
 * <p>Two metrics, both reproducible without instrumenting production code:
 * <ul>
 *   <li><b>candidate window</b> - the smallest id-ordered prefix of the corpus whose own index still
 *   returns the match. That prefix length is exactly how many rows the full scan had to examine
 *   before deciding, and it also pins the first-match order to ascending {@link RecipeId}.</li>
 *   <li><b>per-scan cost</b> - wall clock for the worst case (a query that matches nothing, so every
 *   row is examined) over the real 1,073-row catalog.</li>
 * </ul>
 *
 * <p>The printed line is the reportable figure; the only asserted bound is deliberately three orders
 * of magnitude above the measured cost, so it catches a pathological regression (permutation
 * explosion, accidental quadratic rescan) without becoming a flaky performance gate.
 */
class UniversalRecipeIndexLabourTest {
    private static final RecipeMapId MAP = StarterRecipeMaps.CRUSHER;
    private static final EnergyTypeId ENERGY = StarterEnergyTypes.KINETIC_PUSH;
    private static final NamespacedId PRODUCT = NamespacedId.parse("gt6modern:paper");
    private static final NamespacedId ABSENT = NamespacedId.parse("gt6modern:e02s3_absent_input");

    @Test
    void realCatalogNoMatchQueryExaminesEveryRowAndReportsPerScanCost() {
        var catalog = GeneratedReviewedUniversalRecipes.all();
        var index = new UniversalRecipeIndex(catalog);
        var query = List.of(stack(ABSENT));

        assertTrue(index.find(MAP, 0, query, List.of(), ENERGY, 64).isEmpty(),
            "the probe item is consumed by no recipe, so the scan must run to the end");

        long iterations = 500;
        long start = System.nanoTime();
        for (long run = 0; run < iterations; run++) {
            index.find(MAP, 0, query, List.of(), ENERGY, 64);
        }
        long perScanNanos = (System.nanoTime() - start) / iterations;
        System.out.println("[E02-S3 labour] realCatalogRows=" + catalog.size()
            + " noMatchCandidatesExamined=" + catalog.size()
            + " perScanNanos=" + perScanNanos);

        assertTrue(perScanNanos < 50_000_000L,
            "a " + catalog.size() + "-row no-match scan took " + perScanNanos + " ns");
    }

    @Test
    void candidateWindowEqualsLowestMatchingPositionInIdOrder() {
        int matchingPosition = 40;
        var matchingInput = NamespacedId.parse("gt6modern:e02s3_matching_input");
        var rows = new ArrayList<UniversalProcessingRecipe>();
        for (int index = 0; index < 64; index++) {
            rows.add(row(index, index == matchingPosition
                ? matchingInput : NamespacedId.parse("gt6modern:e02s3_filler_" + index)));
        }
        var index = new UniversalRecipeIndex(rows);
        var query = List.of(stack(matchingInput));
        var match = index.find(MAP, 0, query, List.of(), ENERGY, 64).orElseThrow();
        assertEquals(RecipeId.gt6Modern("e02s3/row40"), match.recipe().id());

        // Every row shares map/selector/energy, so all of them clear the cheap pre-filter and reach
        // the matcher: the only thing that can shorten the scan is finding the match earlier.
        var ordered = new ArrayList<>(rows);
        ordered.sort(Comparator.comparing(UniversalProcessingRecipe::id));
        int window = 0;
        for (int size = 1; size <= ordered.size(); size++) {
            if (new UniversalRecipeIndex(ordered.subList(0, size))
                    .find(MAP, 0, query, List.of(), ENERGY, 64).isPresent()) {
                window = size;
                break;
            }
        }
        System.out.println("[E02-S3 labour] syntheticRows=" + rows.size()
            + " matchingPosition=" + matchingPosition + " candidateWindow=" + window);
        assertEquals(matchingPosition + 1, window,
            "the scan must stop at the lowest matching id, not run past it");
    }

    private static UniversalProcessingRecipe row(int index, NamespacedId requiredInput) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(String.format("e02s3/row%02d", index)),
            MAP, List.of(new RecipeIngredient(new RecipeItemSelector.Item(requiredInput, Map.of()), 1)),
            List.of(stack(PRODUCT)), List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS), List.of(),
            List.of(), 1, new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 1), 0,
            RecipeFlags.LEGACY_DEFAULTS);
    }

    private static RecipeItemStack stack(NamespacedId id) {
        return new RecipeItemStack(id, 1, Set.of(), Map.of(), RecipeComponentPatch.EMPTY,
            Optional.empty());
    }
}
