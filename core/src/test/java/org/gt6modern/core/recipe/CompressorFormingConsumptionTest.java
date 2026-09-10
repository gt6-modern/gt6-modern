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

/** Source Handlers228/232; the real Compressor accepts KU (MultiTileEntities1343). */
class CompressorFormingConsumptionTest {
    @Test void copperIngotCompressesWithoutChangingMaterialOrAmount() {
        compress("ingot", 1, "compressed", 16);
    }

    @Test void nineCopperPlatesBecomeOneDensePlateAndEightAreInsufficient() {
        compress("plate", 9, "plate_dense", 144);
        var insufficient = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("copper"), "plate", 8).orElseThrow();
        assertTrue(new UniversalRecipeIndex(FormingRuleCatalog.all()).find(RecipeMapId.gt6Modern("compressor"),
            List.of(insufficient), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16).isEmpty());
    }

    private static void compress(String form, long amount, String outputForm, long ticks) {
        var input = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("copper"), form, amount).orElseThrow();
        var match = new UniversalRecipeIndex(FormingRuleCatalog.all()).find(RecipeMapId.gt6Modern("compressor"),
            List.of(input), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16);
        assertTrue(match.isPresent(), "Source Compressor must accept actual copper " + form + " x" + amount);
        var actual = match.orElseThrow();
        assertEquals(List.of(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("copper"), outputForm, 1).orElseThrow()),
            actual.recipe().itemOutputs());
        assertEquals(ticks, actual.recipe().durationTicks());
        assertEquals(amount, actual.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
    }
}
