// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.generated.GeneratedReviewedFluidProcessingRecipes;
import org.junit.jupiter.api.Test;

/**
 * T127F batch D: locks the reviewed chemistry/fluid-domain fluid-only recipes.
 *
 * <p>Provenance: every recipe is regenerated from
 * {@code migration/reviewed/batch-003-chem-fluids.json}; values were locked from
 * {@code Loader_Recipes_Chem.java} and {@code Loader_Recipes_Alloys.java} under the
 * D080 arbitration (legacy {@code FL.make}/material-unit amounts, {@code UT.Code.units}
 * rounding, with D129 binding each legacy EUt rate to its catalog consumer family).
 * No chance outputs exist in this batch:
 * legacy {@code Recipe.getOutputs} applies {@code mChances} only to item outputs, and
 * every chance-bearing chemistry call site needs materials/forms outside the current
 * catalogs (see resolutions/008).</p>
 */
class ChemFluidRecipeBatchTest {
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();

    @Test
    void generatedCatalogContainsTheReviewedChemFoodAndPotionsFluidSlices() {
        // 23 chemistry/fluid + 4 P12-F03 Distillery distilled-water + 99 T128 Potions
        // + 1 T128 Food L742 + 4 P12-F03 Drying water-family reviewed fluid recipes.
        assertEquals(135, GeneratedReviewedFluidProcessingRecipes.all().size());
        assertEquals(136, StarterFluidProcessingRecipes.all().size());
    }

    @Test
    void everyRecipeIdIsUniqueAndEveryFluidIsInTheCompleteCatalog() {
        Set<RecipeId> ids = new HashSet<>();
        for (FluidProcessingRecipe recipe : GeneratedReviewedFluidProcessingRecipes.all()) {
            assertTrue(ids.add(recipe.id()), "duplicate recipe id " + recipe.id());
            for (FluidVolume volume : recipe.fluidInputs()) {
                assertKnownFluid(volume.fluidId(), recipe);
            }
            for (FluidVolume volume : recipe.fluidOutputs()) {
                assertKnownFluid(volume.fluidId(), recipe);
            }
        }
    }

    @Test
    void energyUsesTheCatalogConsumerFamilyAtTheLockedLegacyRates() {
        for (FluidProcessingRecipe recipe : GeneratedReviewedFluidProcessingRecipes.all()) {
            if (recipe.recipeMapId().equals(StarterRecipeMaps.FERMENTER)
                || recipe.recipeMapId().equals(StarterRecipeMaps.SMELTER)
                || recipe.recipeMapId().equals(StarterRecipeMaps.DRYING)
                || recipe.recipeMapId().equals(StarterRecipeMaps.DISTILLERY)
                || recipe.recipeMapId().equals(StarterRecipeMaps.STEAM_CRACKING)) {
                assertEquals(StarterEnergyTypes.HEAT, recipe.requiredEnergy().energyType());
            } else if (recipe.recipeMapId().equals(StarterRecipeMaps.CENTRIFUGE)) {
                assertEquals(StarterEnergyTypes.KINETIC_ROTATION,
                    recipe.requiredEnergy().energyType());
            } else {
                assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.requiredEnergy().energyType());
            }
            assertTrue(recipe.requiredEnergy().unitsPerTick() == 16
                || recipe.requiredEnergy().unitsPerTick() == 64
                || recipe.requiredEnergy().unitsPerTick() == 512, recipe.id().toString());
            assertTrue(recipe.durationTicks() > 0);
            assertEquals(0, recipe.selector(), recipe.id().toString());
        }
    }

    @Test
    void smelterAnnealingPassIsVerbatim() {
        FluidProcessingRecipe copper = recipe("smelter/molten_copper_to_annealed_copper");
        assertEquals(StarterRecipeMaps.SMELTER, copper.recipeMapId());
        assertEquals(List.of(new FluidVolume(id("molten_copper"), 1)), copper.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("molten_annealed_copper"), 1)),
            copper.fluidOutputs()
        );
        assertEquals(16, copper.durationTicks());
        assertEquals(16, copper.requiredEnergy().unitsPerTick());

        FluidProcessingRecipe iron = recipe("smelter/molten_iron_to_wrought_iron");
        assertEquals(List.of(new FluidVolume(id("molten_iron"), 1)), iron.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("molten_wrought_iron"), 1)),
            iron.fluidOutputs()
        );
    }

    @Test
    void materialUnitChemistryCarriesTheLegacyRatios() {
        // Loader_Recipes_Chem.java L151: 14 U glycerol + 15 U HNO3 + 21 U H2SO4
        // -> 20 U glyceryl + 6 U SO2 at 1000 mB per unit.
        FluidProcessingRecipe glyceryl = recipe("mixer/glyceryl");
        assertEquals(StarterRecipeMaps.MIXER, glyceryl.recipeMapId());
        assertEquals(800, glyceryl.durationTicks());
        assertEquals(List.of(
            new FluidVolume(id("glycerol"), 14_000),
            new FluidVolume(id("nitric_acid"), 15_000),
            new FluidVolume(id("sulfuric_acid"), 21_000)
        ), glyceryl.fluidInputs());
        assertEquals(List.of(
            new FluidVolume(id("glyceryl"), 20_000),
            new FluidVolume(id("sulfur_dioxide"), 6_000)
        ), glyceryl.fluidOutputs());

        // L155: 2 H2 + ... -> 2 HF (1 U + 1 U -> 2 U).
        FluidProcessingRecipe hf = recipe("mixer/hydrogen_fluoride");
        assertEquals(List.of(
            new FluidVolume(id("hydrogen"), 1_000),
            new FluidVolume(id("fluorine"), 1_000)
        ), hf.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("hydrogen_fluoride"), 2_000)),
            hf.fluidOutputs()
        );

        // L156: H2 + U2 molten sulfur -> U2*3 hydrogen sulfide.
        FluidProcessingRecipe h2s = recipe("mixer/hydrosulfuric_acid");
        assertEquals(List.of(
            new FluidVolume(id("hydrogen"), 1_000),
            new FluidVolume(id("molten_sulfur"), 72)
        ), h2s.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("hydrosulfuric_acid"), 1_500)),
            h2s.fluidOutputs()
        );

        // L157/L158: acid synthesis at material-unit ratios.
        FluidProcessingRecipe hno3 = recipe("mixer/nitric_acid");
        assertEquals(List.of(
            new FluidVolume(id("nitrogen_dioxide"), 6_000),
            new FluidVolume(id("hydrogen_peroxide"), 4_000)
        ), hno3.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("nitric_acid"), 10_000)),
            hno3.fluidOutputs()
        );
        FluidProcessingRecipe h2s2o7 = recipe("mixer/disulfuric_acid");
        assertEquals(List.of(
            new FluidVolume(id("sulfur_trioxide"), 4_000),
            new FluidVolume(id("sulfuric_acid"), 7_000)
        ), h2s2o7.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("disulfuric_acid"), 11_000)),
            h2s2o7.fluidOutputs()
        );

        // L266: 2*U5 fuel + U10 glyceryl -> U2 nitro fuel (legacy mass imbalance kept).
        FluidProcessingRecipe nitro = recipe("mixer/nitro_fuel");
        assertEquals(List.of(
            new FluidVolume(id("fuel"), 400),
            new FluidVolume(id("glyceryl"), 100)
        ), nitro.fluidInputs());
        assertEquals(List.of(new FluidVolume(id("nitro_fuel"), 200)), nitro.fluidOutputs());

        // L267: aqua regia; ambient HCl is the gas per the D080 phase arbitration.
        FluidProcessingRecipe aquaRegia = recipe("mixer/aqua_regia");
        assertEquals(List.of(
            new FluidVolume(id("nitric_acid"), 5_000),
            new FluidVolume(id("hydrochloric_acid"), 8_000)
        ), aquaRegia.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("aqua_regia"), 13_000)),
            aquaRegia.fluidOutputs()
        );

        // L268: U200 He + U200 Ne -> U100 HeNe laser mix.
        FluidProcessingRecipe heNe = recipe("mixer/helium_neon");
        assertEquals(List.of(
            new FluidVolume(id("helium"), 5),
            new FluidVolume(id("neon"), 5)
        ), heNe.fluidInputs());
        assertEquals(List.of(new FluidVolume(id("helium_neon"), 10)), heNe.fluidOutputs());

        // Review-fix recipes (task-4 review): NO oxidation (L154) previously
        // misclassified material-pending by a case-insensitive MT.NO/MT.No lookup.
        FluidProcessingRecipe no2 = recipe("mixer/nitrogen_dioxide");
        assertEquals(List.of(
            new FluidVolume(id("nitrogen_monoxide"), 2_000),
            new FluidVolume(id("oxygen"), 1_000)
        ), no2.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("nitrogen_dioxide"), 3_000)),
            no2.fluidOutputs()
        );
        assertEquals(48, no2.durationTicks());
        assertEquals(16, no2.requiredEnergy().unitsPerTick());

        // L179-L181: calciothermic uranium tetrafluoride reduction family.
        FluidProcessingRecipe uf4 = recipe("mixer/uranium_from_uf4");
        assertEquals(List.of(
            new FluidVolume(id("molten_calcium"), 288),
            new FluidVolume(id("molten_uranium_tetrafluoride"), 720)
        ), uf4.fluidInputs());
        assertEquals(List.of(
            new FluidVolume(id("molten_fluorite"), 864),
            new FluidVolume(id("molten_uranium"), 144)
        ), uf4.fluidOutputs());
        assertEquals(112, uf4.durationTicks());
        FluidProcessingRecipe u238 = recipe("mixer/uranium_238_from_u238f4");
        assertEquals(List.of(
            new FluidVolume(id("molten_calcium"), 288),
            new FluidVolume(id("molten_uranium_238_tetrafluoride"), 720)
        ), u238.fluidInputs());
        assertEquals(List.of(
            new FluidVolume(id("molten_fluorite"), 864),
            new FluidVolume(id("molten_uranium"), 144)
        ), u238.fluidOutputs());
        FluidProcessingRecipe u235 = recipe("mixer/uranium_235_from_u235f4");
        assertEquals(List.of(
            new FluidVolume(id("molten_calcium"), 288),
            new FluidVolume(id("molten_uranium_235_tetrafluoride"), 720)
        ), u235.fluidInputs());
        assertEquals(List.of(
            new FluidVolume(id("molten_fluorite"), 864),
            new FluidVolume(id("molten_uranium_235"), 144)
        ), u235.fluidOutputs());
    }

    @Test
    void crackingAndIsotopeSlicesCarryTheLegacyAmounts() {
        FluidProcessingRecipe propane = recipe("steam_cracking/propane");
        assertEquals(StarterRecipeMaps.STEAM_CRACKING, propane.recipeMapId());
        assertEquals(64, propane.durationTicks());
        assertEquals(16, propane.requiredEnergy().unitsPerTick());
        assertEquals(List.of(
            new FluidVolume(id("steam"), 1_000),
            new FluidVolume(id("propane"), 100)
        ), propane.fluidInputs());
        assertEquals(List.of(
            new FluidVolume(id("hydrogen"), 2),
            new FluidVolume(id("methane"), 27),
            new FluidVolume(id("ethylene"), 42),
            new FluidVolume(id("propylene"), 19)
        ), propane.fluidOutputs());

        FluidProcessingRecipe butane = recipe("steam_cracking/butane");
        assertEquals(List.of(
            new FluidVolume(id("steam"), 1_000),
            new FluidVolume(id("butane"), 100)
        ), butane.fluidInputs());
        assertEquals(List.of(
            new FluidVolume(id("hydrogen"), 5),
            new FluidVolume(id("methane"), 9),
            new FluidVolume(id("ethylene"), 78),
            new FluidVolume(id("propylene"), 3)
        ), butane.fluidOutputs());

        // Loader_Recipes_Chem.java L471/476/477: isotope enrichment cascade.
        FluidProcessingRecipe geothermal = recipe("centrifuge/watergeothermal");
        assertEquals(StarterRecipeMaps.CENTRIFUGE, geothermal.recipeMapId());
        assertEquals(64, geothermal.requiredEnergy().unitsPerTick());
        assertEquals(List.of(new FluidVolume(id("watergeothermal"), 50_000)),
            geothermal.fluidInputs());
        assertEquals(List.of(
            new FluidVolume(id("semiheavy_water"), 100),
            new FluidVolume(id("heavy_water"), 10),
            new FluidVolume(id("tritiated_water"), 1)
        ), geothermal.fluidOutputs());

        FluidProcessingRecipe semiheavy = recipe("centrifuge/semiheavy_water");
        assertEquals(List.of(new FluidVolume(id("semiheavy_water"), 1_000)),
            semiheavy.fluidInputs());
        assertEquals(List.of(
            new FluidVolume(id("heavy_water"), 100),
            new FluidVolume(id("tritiated_water"), 10)
        ), semiheavy.fluidOutputs());

        FluidProcessingRecipe heavy = recipe("centrifuge/heavy_water");
        assertEquals(List.of(new FluidVolume(id("heavy_water"), 1_000)), heavy.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("tritiated_water"), 100)),
            heavy.fluidOutputs()
        );

        // Review fix (L182): UF6 isotope separation at the legacy 5:2 split, 512 EUt.
        FluidProcessingRecipe enrichment = recipe("centrifuge/uf6_enrichment");
        assertEquals(120, enrichment.durationTicks());
        assertEquals(512, enrichment.requiredEnergy().unitsPerTick());
        assertEquals(
            List.of(new FluidVolume(id("uranium_hexafluoride"), 7_000)),
            enrichment.fluidInputs()
        );
        assertEquals(List.of(
            new FluidVolume(id("uranium_238_hexafluoride"), 5_000),
            new FluidVolume(id("uranium_235_hexafluoride"), 2_000)
        ), enrichment.fluidOutputs());

        // L526-528: drying slice, verbatim FL.make mB amounts.
        FluidProcessingRecipe dew = recipe("drying/spectral_dew");
        assertEquals(StarterRecipeMaps.DRYING, dew.recipeMapId());
        assertEquals(List.of(new FluidVolume(id("spectral_dew"), 10)), dew.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("distilled_water"), 8)),
            dew.fluidOutputs()
        );
        FluidProcessingRecipe mineral = recipe("drying/potion_mineralwater");
        assertEquals(
            List.of(new FluidVolume(id("potion_mineralwater"), 10)),
            mineral.fluidInputs()
        );
        assertEquals(
            List.of(new FluidVolume(id("distilled_water"), 8)),
            mineral.fluidOutputs()
        );
        FluidProcessingRecipe geoDry = recipe("drying/watergeothermal");
        assertEquals(List.of(new FluidVolume(id("watergeothermal"), 25)), geoDry.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("distilled_water"), 20)),
            geoDry.fluidOutputs()
        );

        // L534-537: Distillery distilled-water slice, verbatim FL.make mB amounts at
        // the same water-family ratios as the Drying slice (RM.Distillery registration).
        FluidProcessingRecipe water = recipe("distillery/water_to_distilled");
        assertEquals(StarterRecipeMaps.DISTILLERY, water.recipeMapId());
        assertEquals(16, water.durationTicks());
        assertEquals(16, water.requiredEnergy().unitsPerTick());
        assertEquals(StarterEnergyTypes.HEAT, water.requiredEnergy().energyType());
        assertEquals(List.of(new FluidVolume(FluidId.parse("minecraft:water"), 10)), water.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("distilled_water"), 8)),
            water.fluidOutputs()
        );
        FluidProcessingRecipe geoDistill = recipe("distillery/watergeothermal_to_distilled");
        assertEquals(List.of(new FluidVolume(id("watergeothermal"), 25)), geoDistill.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("distilled_water"), 20)),
            geoDistill.fluidOutputs()
        );
        assertEquals(16, geoDistill.durationTicks());
        assertEquals(16, geoDistill.requiredEnergy().unitsPerTick());
        assertEquals(8, recipe("distillery/spectral_dew_to_distilled")
            .fluidOutputs().getFirst().amountMb());
        assertEquals(8, recipe("distillery/potion_mineralwater_to_distilled")
            .fluidOutputs().getFirst().amountMb());
    }

    @Test
    void reviewedSliceIndexesDeterministicallyWithTheStarterBronzeRecipe() {
        FluidRecipeIndex index = new FluidRecipeIndex(StarterFluidProcessingRecipes.all());
        assertEquals(136, index.size());
        assertNotNull(index.findById(RecipeId.gt6Modern("mixer/molten_bronze")));
        assertNotNull(index.findById(RecipeId.gt6Modern("mixer/aqua_regia")));
        assertNotNull(index.findById(RecipeId.gt6Modern("centrifuge/uf6_enrichment")));
    }

    private static FluidProcessingRecipe recipe(String id) {
        return GeneratedReviewedFluidProcessingRecipes.all().stream()
            .filter(candidate -> candidate.id().equals(RecipeId.gt6Modern(id)))
            .findFirst()
            .orElseThrow();
    }

    private static FluidId id(String path) {
        return FluidId.gt6Modern(path);
    }

    private static void assertKnownFluid(FluidId fluidId, FluidProcessingRecipe recipe) {
        // D143: vanilla minecraft:water is a platform runtime fluid outside the
        // T127C catalog; the recipe runtime resolves it at consumption time.
        if ("minecraft:water".equals(fluidId.toString())) {
            return;
        }
        assertTrue(
            FLUIDS.get(fluidId).isPresent(),
            "fluid missing from the complete T127C catalog: " + fluidId
                + " (recipe " + recipe.id() + ")"
        );
    }
}
