// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.junit.jupiter.api.Test;

/** Handlers633/636 and Prefix218: fluid scales with quality, not input material units. */
class CutterFormingConsumptionTest {
    @Test void copperPlateCuttingKeepsTinyDustResidueAndDistinctLubricantCosts() {
        cut("plate", "water", 256, 256, "plate_tiny", 8, List.of(material("dust_tiny", 1)));
        cut("plate", "lubricant", 64, 64, "plate_tiny", 8, List.of(material("dust_tiny", 1)));
    }

    @Test void copperBlockCuttingDoesNotMultiplyWaterByNineAndReturnsOneDust() {
        cut("block_solid", "water", 448, 448, "plate", 8, List.of(material("dust", 1)));
    }

    private static void cut(String inputForm, String fluidName, long fluidAmount, long ticks,
                            String primaryForm, int count, List<RecipeItemStack> residue) {
        var input = material(inputForm, 1);
        var fluid = new FluidVolume(fluidName.equals("water") ? StarterFluids.WATER
            : CompleteFluidCatalog.loadDefault().resolveLegacyName(fluidName).orElseThrow().id(), fluidAmount);
        var match = new UniversalRecipeIndex(FormingRuleCatalog.all()).find(RecipeMapId.gt6Modern("cutter"),
            List.of(input), List.of(fluid), StarterEnergyTypes.KINETIC_ROTATION, 32);
        assertTrue(match.isPresent(), "Source Cutter must accept exact " + inputForm + "/" + fluidName + " costs");
        var actual = match.orElseThrow();
        assertEquals(ticks, actual.recipe().durationTicks());
        assertEquals(List.of(fluid), actual.consumedFluids());
        var expectedOutputs = new java.util.ArrayList<RecipeItemStack>();
        expectedOutputs.add(material(primaryForm, count));
        expectedOutputs.addAll(residue);
        assertEquals(expectedOutputs, actual.recipe().itemOutputs());
        assertEquals(java.util.Collections.nCopies(expectedOutputs.size(), 10000), actual.recipe().outputChances());
        assertEquals(1, actual.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
    }

    private static RecipeItemStack material(String form, int count) {
        return CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("copper"), form, count).orElseThrow();
    }
}
