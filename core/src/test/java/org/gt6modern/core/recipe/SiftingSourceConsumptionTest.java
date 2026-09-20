// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.junit.jupiter.api.Test;

/** Approved single F02-support source row Handlers62, not the neighboring Crusher domain. */
class SiftingSourceConsumptionTest {
    @Test void oneCopperPebbleProducesThreeDustWithActualSourceWork() {
        var input = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("copper"), "pebbles", 1).orElseThrow();
        var expected = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("copper"), "dust", 3).orElseThrow();
        var index = new UniversalRecipeIndex(FormingRuleCatalog.all());
        var matched = index.find(RecipeMapId.gt6Modern("sifting"), List.of(input), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16);
        assertTrue(matched.isPresent(), "Actual Handlers62 sifting must accept the source copper pebbles identity");
        var match = matched.orElseThrow();
        assertEquals(List.of(expected), match.recipe().itemOutputs());
        assertEquals(1536, match.recipe().durationTicks()); // OP146:3U, multiplier512, Cu toolQuality0.
        assertEquals(16, match.recipe().energy().unitsPerTick());
        assertEquals(1, match.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
        assertTrue(index.find(RecipeMapId.gt6Modern("sifting"), List.of(expected), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).isEmpty(), "Source accepts pebbles, not arbitrary dust");
    }
}
