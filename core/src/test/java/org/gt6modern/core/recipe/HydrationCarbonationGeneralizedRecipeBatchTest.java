// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.recipe.generated.GeneratedReviewedGeneralizedRecipes;
import org.junit.jupiter.api.Test;

/**
 * P12-F03 batch-013: locks the sixteen Mixer Si/Mn hydration and Ca/Mg
 * carbonation recipes (Loader_Recipes_Chem.java L47-L48 and L53-L54, expanded
 * over the four reviewed water-family fluids): 1 Si/Mn dust + 6000 mB water ->
 * 1 U*4 hydrogen gas + oxide dust, or 1 Ca/Mg dust + 3 U CO2 gas + 3000 mB
 * water -> 1 U*2 hydrogen gas + 5 U carbonate dust; 112 ticks, EUt 16 on the
 * mixer catalog consumer family (D129).
 */
class HydrationCarbonationGeneralizedRecipeBatchTest {
    private static final MachineCatalog CATALOG = MachineCatalog.loadDefault();
    private static final FluidId HYDROGEN = FluidId.parse("gt6modern:hydrogen");
    private static final FluidId CARBON_DIOXIDE = FluidId.parse("gt6modern:carbon_dioxide");

    private static final List<String> WATERS = List.of(
        "minecraft_water", "gt6modern_potion_mineralwater",
        "gt6modern_distilled_water", "gt6modern_spectral_dew");

    @Test
    void containsExactlyTheSixteenReviewedHydrationAndCarbonationRecipes() {
        List<ProcessingRecipe> mixer = GeneratedReviewedGeneralizedRecipes.all().stream()
            .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.MIXER))
            .toList();
        // batch-010 (16) + batch-012 (12) + batch-013 (16).
        assertEquals(44, mixer.size());
        assertEquals(44, mixer.stream().map(ProcessingRecipe::id).distinct().count());
        Set<String> ids = mixer.stream().map(recipe -> recipe.id().toString())
            .collect(Collectors.toSet());
        for (String metal : List.of("silicon", "manganese", "calcium", "magnesium")) {
            String product = switch (metal) {
                case "silicon" -> "silicon_dioxide";
                case "manganese" -> "manganese_dioxide";
                case "calcium" -> "calcium_carbonate";
                default -> "magnesium_carbonate";
            };
            for (String water : WATERS) {
                assertTrue(ids.contains("gt6modern:mixer/" + metal + "_to_" + product
                        + "_" + water),
                    metal + "/" + water);
            }
        }
    }

    @Test
    void siliconHydrationRowIsVerbatim() {
        ProcessingRecipe recipe = GeneratedReviewedGeneralizedRecipes.all().stream()
            .filter(item -> item.id().equals(
                RecipeId.gt6Modern("mixer/silicon_to_silicon_dioxide_minecraft_water")))
            .findFirst()
            .orElseThrow();
        assertEquals(
            List.of("gt6modern:silicon/gt6modern:dust:1"),
            recipe.itemInputs().stream()
                .map(input -> input.variant().materialId() + "/" + input.variant().formId()
                    + ":" + input.itemCount())
                .toList()
        );
        assertEquals(List.of(new FluidVolume(FluidId.parse("minecraft:water"), 6000)),
            recipe.fluidInputs());
        assertEquals(List.of(new FluidVolume(HYDROGEN, 4000)), recipe.fluidOutputs());
        assertEquals(
            List.of("gt6modern:silicon_dioxide/gt6modern:dust:3"),
            recipe.outputs().stream()
                .map(output -> output.variant().materialId() + "/" + output.variant().formId()
                    + ":" + output.itemCount())
                .toList()
        );
        assertEquals(112, recipe.durationTicks());
        assertEquals(ProcessingRecipe.NO_SPECIAL_VALUE, recipe.specialValue());
    }

    @Test
    void calciumCarbonationRowIsVerbatim() {
        ProcessingRecipe recipe = GeneratedReviewedGeneralizedRecipes.all().stream()
            .filter(item -> item.id().equals(
                RecipeId.gt6Modern("mixer/calcium_to_calcium_carbonate_minecraft_water")))
            .findFirst()
            .orElseThrow();
        assertEquals(
            List.of("gt6modern:calcium/gt6modern:dust:1"),
            recipe.itemInputs().stream()
                .map(input -> input.variant().materialId() + "/" + input.variant().formId()
                    + ":" + input.itemCount())
                .toList()
        );
        assertEquals(
            List.of(new FluidVolume(CARBON_DIOXIDE, 3000),
                new FluidVolume(FluidId.parse("minecraft:water"), 3000)),
            recipe.fluidInputs());
        assertEquals(List.of(new FluidVolume(HYDROGEN, 2000)), recipe.fluidOutputs());
        assertEquals(
            List.of("gt6modern:calcium_carbonate/gt6modern:dust:5"),
            recipe.outputs().stream()
                .map(output -> output.variant().materialId() + "/" + output.variant().formId()
                    + ":" + output.itemCount())
                .toList()
        );
        assertEquals(112, recipe.durationTicks());
        assertEquals(ProcessingRecipe.NO_SPECIAL_VALUE, recipe.specialValue());
    }

    @Test
    void energyUsesTheMixerCatalogConsumerFamilyAtEu16() {
        for (ProcessingRecipe recipe : GeneratedReviewedGeneralizedRecipes.all()) {
            if (!recipe.recipeMapId().equals(StarterRecipeMaps.MIXER)) {
                continue;
            }
            assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType(),
                recipe.id().toString());
            assertEquals(16, recipe.energy().unitsPerTick(), recipe.id().toString());
            assertTrue(RecipeEnergyBinding.isEnergyTypeAccepted(CATALOG, recipe),
                recipe.id().toString());
        }
    }
}
