// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodItemRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodBeeDropRuleTest {
    @Test
    void honeyDropKeepsCleanInstallFluidRoutesWhenOptionalPropolisIsAbsent() {
        // Food534-537: FR propolis is optional. A clean install still keeps the
        // two 100 mB Honey routes and has no fabricated solid replacement.
        var drop = item("example:honey_drop", "dropHoney");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(drop)));
        for (var map : List.of(StarterRecipeMaps.SQUEEZER, StarterRecipeMaps.JUICER)) {
            var recipe = index.find(map, List.of(drop), List.of(),
                StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
            assertEquals(16, recipe.durationTicks());
            assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("for_honey"), 100)),
                recipe.fluidOutputs());
            assertTrue(recipe.itemOutputs().isEmpty());
            assertTrue(recipe.outputChances().isEmpty());
        }
    }

    @Test
    void honeydewDropKeepsBothHundredMillibucketExtractionRoutes() {
        // Food539-542: one registered drop is accepted by both machines and
        // each produces exactly 100 mB Honeydew with no solid output.
        var drop = item("example:honeydew_drop", "dropHoneydew");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(drop)));
        for (var map : List.of(StarterRecipeMaps.SQUEEZER, StarterRecipeMaps.JUICER)) {
            var recipe = index.find(map, List.of(drop), List.of(),
                StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
            assertEquals(16, recipe.durationTicks());
            assertTrue(recipe.itemOutputs().isEmpty());
            assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("honeydew"), 100)),
                recipe.fluidOutputs());
        }
    }

    @Test
    void royalJellyDropKeepsAmbrosiaAndTwoExtractionRoutes() {
        // Food544-548: Mixer consumes Honeydew200 and emits Ambrosia400;
        // Squeezer/Juicer independently extract RoyalJelly100.
        var drop = item("example:royal_jelly_drop", "dropRoyalJelly");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(drop)));
        var honeydew = List.of(new FluidVolume(FluidId.gt6Modern("honeydew"), 200));
        var mixer = index.find(StarterRecipeMaps.MIXER, List.of(drop), honeydew,
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertEquals(16, mixer.durationTicks());
        assertTrue(mixer.itemOutputs().isEmpty());
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("potion_ambrosia"), 400)),
            mixer.fluidOutputs());
        for (var map : List.of(StarterRecipeMaps.SQUEEZER, StarterRecipeMaps.JUICER)) {
            var recipe = index.find(map, List.of(drop), List.of(),
                StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
            assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("royaljelly"), 100)),
                recipe.fluidOutputs());
            assertTrue(recipe.itemOutputs().isEmpty());
        }
    }

    private static RecipeItemStack item(String id, String sourceName) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            Set.of(FoodCropRuleCatalog.tag(sourceName)), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
