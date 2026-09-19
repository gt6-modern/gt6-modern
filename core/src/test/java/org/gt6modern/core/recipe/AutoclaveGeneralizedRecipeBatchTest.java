// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.material.ChemistryMaterials;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.generated.GeneratedReviewedGeneralizedRecipes;
import org.junit.jupiter.api.Test;

/**
 * T127F batch D2 (D082): locks the twelve chance-bearing Autoclave bauxite recipes
 * (Loader_Recipes_Chem.java L274–285) migrated through {@code ProcessingRecipe.generalized}
 * — the first real exercise of the batch A value model's item+fluid+chance surface.
 *
 * <p>Values are verbatim: {@code addRecipe2(T, 0, 1500|3000, {10000,5000,5000}, ...)} with
 * FL.Steam.make(48000|96000) and FL.DistW.make(1050|2100); EUt 0 means the process energy
 * arrives with the consumed steam (D081 zero-rate semantics).</p>
 */
class AutoclaveGeneralizedRecipeBatchTest {
    private static final MachineCatalog CATALOG = MachineCatalog.loadDefault();
    private static final FluidId STEAM = FluidId.parse("gt6modern:steam");
    private static final FluidId DISTILLED_WATER = FluidId.parse("gt6modern:distilled_water");

    @Test
    void containsExactlyTheTwelveReviewedAutoclaveRecipes() {
        List<ProcessingRecipe> autoclave = GeneratedReviewedGeneralizedRecipes.all().stream()
            .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.AUTOCLAVE))
            .toList();
        // T127G added the batch-005 CokeOven slice (15 rows, own test); the generated
        // aggregate now carries 27 recipes — only the autoclave map belongs here.
        // P12-F03 batch-013 adds the sixteen Mixer Si/Mn hydration + Ca/Mg
        // carbonation rows (own test).
        assertEquals(83, GeneratedReviewedGeneralizedRecipes.all().size());
        assertEquals(12, autoclave.size());
        Set<String> ids = autoclave.stream()
            .map(recipe -> recipe.id().toString())
            .collect(Collectors.toSet());
        assertEquals(12, ids.size());
        assertTrue(ids.contains("gt6modern:autoclave/bauxite_koh_dust"));
        assertTrue(ids.contains("gt6modern:autoclave/bauxite_sodium_hydroxide_tiny_dust_double"));
    }

    @Test
    void everyRecipeCarriesRealNonFullChanceSemantics() {
        for (ProcessingRecipe recipe : GeneratedReviewedGeneralizedRecipes.all()) {
            if (!recipe.recipeMapId().equals(StarterRecipeMaps.AUTOCLAVE)) {
                continue;
            }
            assertTrue(recipe.hasChanceOutputs(), recipe.id().toString());
            assertEquals(3, recipe.outputs().size(), recipe.id().toString());
            assertEquals(10000, recipe.outputChanceBasisPoints(0), recipe.id().toString());
            assertEquals(5000, recipe.outputChanceBasisPoints(1), recipe.id().toString());
            assertEquals(5000, recipe.outputChanceBasisPoints(2), recipe.id().toString());
            // EUt 0 with the ELECTRICITY family: the Autoclave is TU-driven, and the
            // zero rate draws no machine energy, so the family join passes (D081).
            assertEquals(0, recipe.energy().unitsPerTick(), recipe.id().toString());
            assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType());
            assertEquals(0, recipe.requiredPower().unitsPerTick());
            assertTrue(RecipeEnergyBinding.isEnergyTypeAccepted(CATALOG, recipe),
                recipe.id().toString());
        }
    }

    @Test
    void singleBatchRecipeIsLockedVerbatim() {
        ProcessingRecipe recipe = find("autoclave/bauxite_koh_dust");
        // addRecipe2(T, 0, 1500, {10000,5000,5000}, dust Bauxite 1, dustSmall KOH 6,
        // FL.Steam.make(48000), FL.DistW.make(300+750), dust KAlO2 2,
        // crushedCentrifugedTiny Ilmenite 2, crushedCentrifugedTiny TiO2 1).
        assertEquals(1500, recipe.durationTicks());
        assertEquals(
            List.of(
                "gt6modern:bauxite/gt6modern:dust:1",
                "gt6modern:potassium_hydroxide/gt6modern:small_dust:6"
            ),
            recipe.itemInputs().stream()
                .map(input -> input.variant().materialId() + "/" + input.variant().formId()
                    + ":" + input.itemCount())
                .toList()
        );
        assertEquals(
            List.of(new FluidVolume(STEAM, 48000)),
            recipe.fluidInputs()
        );
        assertEquals(
            List.of(new FluidVolume(DISTILLED_WATER, 1050)),
            recipe.fluidOutputs()
        );
        assertEquals(
            List.of(
                "gt6modern:potassium_aluminate/gt6modern:dust:2",
                "gt6modern:ilmenite/gt6modern:crushed_centrifuged_tiny:2",
                "gt6modern:rutile/gt6modern:crushed_centrifuged_tiny:1"
            ),
            recipe.outputs().stream()
                .map(output -> output.variant().materialId() + "/" + output.variant().formId()
                    + ":" + output.itemCount())
                .toList()
        );
    }

    @Test
    void doubleBatchDoublesAmountsAndDurations() {
        // L279: dustTiny Bauxite 18 + dust KOH 3, 3000 ticks, steam 96000, DistW 2100.
        ProcessingRecipe recipe = find("autoclave/bauxite_koh_tiny_dust_double");
        assertEquals(3000, recipe.durationTicks());
        assertEquals(18, recipe.itemInputs().getFirst().itemCount());
        assertEquals(96000, recipe.fluidInputs().getFirst().amountMb());
        assertEquals(2100, recipe.fluidOutputs().getFirst().amountMb());
        assertEquals(4, recipe.outputs().getFirst().itemCount());
    }

    @Test
    void indexMatchesOnlyWithBothItemInputsAndTheSteamFluid() {
        RecipeIndex index = new RecipeIndex(GeneratedReviewedGeneralizedRecipes.all());
        MaterialFormStack bauxiteDust = stack(ChemistryMaterials.BAUXITE, StarterMaterialForms.DUST, 1);
        MaterialFormStack kohSmall = stack(
            ChemistryMaterials.POTASSIUM_HYDROXIDE, StarterMaterialForms.SMALL_DUST, 6);

        Optional<ProcessingRecipe> missingFluid = index.find(
            StarterRecipeMaps.AUTOCLAVE,
            List.of(bauxiteDust, kohSmall),
            List.of(),
            0
        );
        assertTrue(missingFluid.isEmpty(), "autoclave recipes require the steam fluid input");

        Optional<ProcessingRecipe> matched = index.find(
            StarterRecipeMaps.AUTOCLAVE,
            List.of(bauxiteDust, kohSmall),
            List.of(new FluidVolume(STEAM, 48000)),
            0
        );
        assertTrue(matched.isPresent());
        assertEquals("gt6modern:autoclave/bauxite_koh_dust", matched.orElseThrow().id().toString());

        Optional<ProcessingRecipe> shortOnSteam = index.find(
            StarterRecipeMaps.AUTOCLAVE,
            List.of(bauxiteDust, kohSmall),
            List.of(new FluidVolume(STEAM, 47999)),
            0
        );
        assertTrue(shortOnSteam.isEmpty(), "steam is a consumed input, not a template");

        Optional<ProcessingRecipe> missingSecondInput = index.find(
            StarterRecipeMaps.AUTOCLAVE,
            List.of(bauxiteDust),
            List.of(new FluidVolume(STEAM, 48000)),
            0
        );
        assertTrue(missingSecondInput.isEmpty(), "the caustic dust input is consumed");
    }

    @Test
    void distinctSodiumVariantUsesItsOwnChemistry() {
        ProcessingRecipe recipe = find("autoclave/bauxite_sodium_hydroxide_dust");
        assertEquals(
            "gt6modern:sodium_hydroxide",
            recipe.itemInputs().get(1).variant().materialId().toString()
        );
        assertEquals(
            "gt6modern:sodium_aluminate",
            recipe.outputs().getFirst().variant().materialId().toString()
        );
    }

    private static ProcessingRecipe find(String path) {
        return GeneratedReviewedGeneralizedRecipes.all().stream()
            .filter(recipe -> recipe.id().equals(RecipeId.gt6Modern(path)))
            .findFirst()
            .orElseThrow();
    }

    private static MaterialFormStack stack(
        org.gt6modern.core.material.Material material,
        org.gt6modern.core.form.MaterialForm form,
        long count
    ) {
        return new MaterialFormStack(new MaterialFormVariant(material, form), count);
    }
}
