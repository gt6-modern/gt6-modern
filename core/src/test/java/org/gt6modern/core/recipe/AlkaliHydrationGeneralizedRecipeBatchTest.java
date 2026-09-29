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
 * P12-F03 batch-012: locks the twelve Mixer alkali-metal hydration recipes
 * (Loader_Recipes_Chem.java L49-L51, expanded over the four reviewed water-family
 * fluids): 1 Na/K/Li dust + 3000 mB water -> 1 U hydrogen gas + 3 hydroxide dust;
 * 64 ticks, EUt 16 on the mixer catalog consumer family (D129).
 */
class AlkaliHydrationGeneralizedRecipeBatchTest {
    private static final MachineCatalog CATALOG = MachineCatalog.loadDefault();
    private static final FluidId HYDROGEN = FluidId.parse("gt6modern:hydrogen");

    @Test
    void containsExactlyTheTwelveReviewedAlkaliHydrationRecipes() {
        List<ProcessingRecipe> mixer = GeneratedReviewedGeneralizedRecipes.all().stream()
            .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.MIXER))
            .toList();
        // batch-010 salt-family hydration (16) + batch-012 alkali hydration (12)
        // + batch-013 Si/Mn hydration and Ca/Mg carbonation (16).
        assertEquals(44, mixer.size());
        assertEquals(44, mixer.stream().map(ProcessingRecipe::id).distinct().count());
        Set<String> ids = mixer.stream().map(recipe -> recipe.id().toString())
            .collect(Collectors.toSet());
        for (String metal : List.of("sodium", "potassium", "lithium")) {
            for (String water : List.of(
                "minecraft_water", "gt6modern_potion_mineralwater",
                "gt6modern_distilled_water", "gt6modern_spectral_dew")) {
                assertTrue(ids.contains("gt6modern:mixer/" + metal + "_to_" + metal
                        + "_hydroxide_" + water),
                    metal + "/" + water);
            }
        }
    }

    @Test
    void sodiumRowIsVerbatim() {
        ProcessingRecipe recipe = GeneratedReviewedGeneralizedRecipes.all().stream()
            .filter(item -> item.id().equals(
                RecipeId.gt6Modern("mixer/sodium_to_sodium_hydroxide_minecraft_water")))
            .findFirst()
            .orElseThrow();
        assertEquals(
            List.of("gt6modern:sodium/gt6modern:dust:1"),
            recipe.itemInputs().stream()
                .map(input -> input.variant().materialId() + "/" + input.variant().formId()
                    + ":" + input.itemCount())
                .toList()
        );
        assertEquals(List.of(new FluidVolume(FluidId.parse("minecraft:water"), 3000)),
            recipe.fluidInputs());
        assertEquals(List.of(new FluidVolume(HYDROGEN, 1000)), recipe.fluidOutputs());
        assertEquals(
            List.of("gt6modern:sodium_hydroxide/gt6modern:dust:3"),
            recipe.outputs().stream()
                .map(output -> output.variant().materialId() + "/" + output.variant().formId()
                    + ":" + output.itemCount())
                .toList()
        );
        assertEquals(64, recipe.durationTicks());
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
