// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.junit.jupiter.api.Test;

class LegacyDyeFluidRecipesTest {
    private static final List<String> SUFFIXES = List.of(
        "black", "red", "green", "brown", "blue", "purple", "cyan", "lightgray",
        "gray", "pink", "lime", "yellow", "lightblue", "magenta", "orange", "white"
    );

    @Test
    void exposesTheExactFiftyTwoLegacyDyeSourcesAndTheirStackAmounts() {
        for (int color = 0; color < SUFFIXES.size(); color++) {
            String suffix = SUFFIXES.get(color);
            var sources = LegacyDyeFluidRecipes.requiredSources(color);
            assertEquals("dye.watermixed." + suffix, sources.get(0).legacyName());
            assertEquals("dye.flower." + suffix, sources.get(1).legacyName());
            assertEquals("dye.chemical." + suffix, sources.get(2).legacyName());
            assertEquals(144, sources.get(0).sourceAmountMb());
            assertEquals(144, sources.get(1).sourceAmountMb());
            assertEquals(144, sources.get(2).sourceAmountMb());
        }
        assertEquals("squidink", LegacyDyeFluidRecipes.requiredSources(0).get(3).legacyName());
        assertEquals("indigo", LegacyDyeFluidRecipes.requiredSources(4).get(3).legacyName());
        assertEquals("blueberryjuice", LegacyDyeFluidRecipes.requiredSources(4).get(4).legacyName());
        assertEquals(250, LegacyDyeFluidRecipes.requiredSources(4).get(4).sourceAmountMb());
        assertEquals("binnie.juicecranberry", LegacyDyeFluidRecipes.requiredSources(1).get(3).legacyName());
        assertEquals(250, LegacyDyeFluidRecipes.requiredSources(1).get(3).sourceAmountMb());
        assertEquals(52, java.util.stream.IntStream.range(0, 16)
            .map(color -> LegacyDyeFluidRecipes.requiredSources(color).size()).sum());
    }

    @Test
    void scalesEverySourceAmountWithThePinnedRoundUpRule() {
        assertEquals(List.of(6L, 6L, 6L, 6L),
            LegacyDyeFluidRecipes.resolveRequired(0, 24, CompleteFluidCatalog.loadDefault())
                .stream().map(volume -> volume.amountMb()).toList());
        assertEquals(List.of(3L, 3L, 3L, 6L),
            LegacyDyeFluidRecipes.resolveRequired(1, 48, CompleteFluidCatalog.loadDefault())
                .stream().map(volume -> volume.amountMb()).toList());
        assertEquals(List.of(1L, 1L, 1L, 1L, 2L),
            LegacyDyeFluidRecipes.resolveRequired(4, 144, CompleteFluidCatalog.loadDefault())
                .stream().map(volume -> volume.amountMb()).toList());
        assertEquals(11, LegacyDyeFluidRecipes.scaleRoundUp(250, 24));
        assertEquals(6, LegacyDyeFluidRecipes.scaleRoundUp(250, 48));
        assertEquals(2, LegacyDyeFluidRecipes.scaleRoundUp(250, 144));
    }

    @Test
    void rejectsInvalidColorsDivisorsAndMissingRequiredCatalogEntries() {
        assertThrows(IllegalArgumentException.class,
            () -> LegacyDyeFluidRecipes.requiredSources(-1));
        assertThrows(IllegalArgumentException.class,
            () -> LegacyDyeFluidRecipes.requiredSources(16));
        assertThrows(IllegalArgumentException.class,
            () -> LegacyDyeFluidRecipes.scaleRoundUp(1000, 0));
        assertThrows(IllegalStateException.class,
            () -> LegacyDyeFluidRecipes.resolveRequired(
                0, 24, new CompleteFluidCatalog(List.of(), List.of())));
    }
}
