// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class MaterialBathConsumptionTest {
    @Test void oakRodTreatmentUsesFiftySeedOilAndSeventyTwoTicksWithoutPower() {
        bath("oak", "wood_treated", "stick", "seedoil", 50, 72);
    }
    @Test void woodPolishingKeepsDistinctFishAndWhaleOilCosts() {
        bath("oak", "wood_polished", "stick", "fishoil", 500, 72);
        bath("oak", "wood_polished", "stick", "whaleoil", 250, 72);
    }
    @Test void leadPlateTransmutationUsesOneEighthOfSourceMoltenMidasiumUnit() {
        bath("lead", "gold", "plate", "molten.midasium", 18, 144);
    }
    @Test void steeleafFireleafBathKeepsLiteralLAtOneHundredFortyFour() {
        bath("steeleaf", "fireleaf", "plate", "fieryblood", 144, 144);
        bath("steeleaf", "fireleaf", "plate", "fierytears", 144, 144);
    }
    private static void bath(String input, String output, String form, String fluid, int amount, int ticks) {
        var stack = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(input), form, 1).orElseThrow();
        var volume = new FluidVolume(CompleteFluidCatalog.loadDefault().resolveLegacyName(fluid).orElseThrow().id(), amount);
        var index = new UniversalRecipeIndex(FormingRuleCatalog.all());
        var matched = index.find(RecipeMapId.gt6Modern("bath"), List.of(stack), List.of(volume),
            StarterEnergyTypes.ELECTRICITY, 0);
        assertTrue(matched.isPresent(), "Pinned material Bath must accept exact source fluid quantity: " + input + "/" + fluid);
        var match = matched.orElseThrow();
        assertEquals(List.of(volume), match.consumedFluids());
        assertEquals(ticks, match.recipe().durationTicks());
        assertEquals(0, match.recipe().energy().unitsPerTick());
        assertEquals("\"gt6modern:" + output + "\"", match.recipe().itemOutputs().getFirst().components()
            .get(NamespacedId.parse("gt6modern:material_id")));
        assertEquals(1, match.recipe().itemOutputs().getFirst().itemCount());
    }
}
