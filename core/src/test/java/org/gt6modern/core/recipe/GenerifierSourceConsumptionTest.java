// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.junit.jupiter.api.Test;

/** Handlers734 and MT3394 late assignment: Oilshale generifies directly to Shale, not Stone. */
class GenerifierSourceConsumptionTest {
    @Test void oilshaleDustUsesItsFinalDirectShaleTarget() {
        var input = material("MT.Oilshale", "dust");
        var found = new UniversalRecipeIndex(FormingRuleCatalog.all()).find(RecipeMapId.gt6Modern("generifier"),
            List.of(input), List.of(), StarterEnergyTypes.ELECTRICITY, 0);
        assertTrue(found.isPresent(), "Source generifier must process actual Oilshale dust");
        var match = found.orElseThrow();
        assertEquals(List.of(material("MT.STONES.Shale", "dust")), match.recipe().itemOutputs());
        assertEquals(1, match.recipe().durationTicks());
        assertEquals(1, match.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
        assertEquals(0, match.recipe().energy().unitsPerTick());
    }

    @Test void tinyOilshaleRetainsItsPrefixAndMinimumOneTick() {
        var input = material("MT.Oilshale", "dust_tiny");
        var found = new UniversalRecipeIndex(FormingRuleCatalog.all()).find(RecipeMapId.gt6Modern("generifier"),
            List.of(input), List.of(), StarterEnergyTypes.ELECTRICITY, 0);
        assertTrue(found.isPresent(), "Source generifier must preserve an available fractional form");
        assertEquals(List.of(material("MT.STONES.Shale", "dust_tiny")), found.orElseThrow().recipe().itemOutputs());
        assertEquals(1, found.orElseThrow().recipe().durationTicks());
    }

    private static RecipeItemStack material(String symbol, String form) {
        var material = MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
        return CatalogRecipeFormResolver.resolve(material, form, 1).orElseThrow();
    }
}
