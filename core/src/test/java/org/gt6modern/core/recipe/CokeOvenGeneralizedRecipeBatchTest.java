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
import org.gt6modern.core.material.CoalFamilyMaterials;
import org.gt6modern.core.recipe.generated.GeneratedReviewedGeneralizedRecipes;
import org.junit.jupiter.api.Test;

/**
 * T127G (D087): locks the fifteen migrated CokeOven rows (Loader_Recipes_Other.java
 * L775–L815 core-form slice, batch-005) through {@code ProcessingRecipe.generalized}.
 *
 * <p>Values are verbatim: {@code addRecipe1(T, 0, 3600, <prefix>.mat(MT.X, n), NF,
 * MT.Creosote|Oil.liquid(U-fraction, F), <prefix>.mat(MT.Y, n))} with the legacy default
 * liquid unit U = 1000 mB (OreDictMaterial.java L313), so U2 = 500, 3*U4 = 750 and
 * U4 = 250 mB; EUt 0 = heat-driven process (D081 zero-rate semantics). Oil is resolved
 * by its legacy fluid name (gt6modern:oil is EXPLICIT_CREATE without material binding).</p>
 */
class CokeOvenGeneralizedRecipeBatchTest {
    private static final MachineCatalog CATALOG = MachineCatalog.loadDefault();
    private static final FluidId CREOSOTE = FluidId.parse("gt6modern:creosote");
    private static final FluidId OIL = FluidId.parse("gt6modern:oil");

    private static List<ProcessingRecipe> cokeOven() {
        return GeneratedReviewedGeneralizedRecipes.all().stream()
            .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.COKE_OVEN))
            .toList();
    }

    @Test
    void containsExactlyTheFifteenReviewedCokeOvenRecipes() {
        assertEquals(15, cokeOven().size());
        Set<String> ids = cokeOven().stream()
            .map(recipe -> recipe.id().toString())
            .collect(Collectors.toSet());
        assertEquals(15, ids.size());
        assertTrue(ids.contains("gt6modern:coke_oven/coal_nugget"));
        assertTrue(ids.contains("gt6modern:coke_oven/lignite_crushed_tiny"));
        assertTrue(ids.contains("gt6modern:coke_oven/oil_shale_crushed_centrifuged_tiny"));
    }

    @Test
    void everyRecipeCarriesTheCokeOvenSemantics() {
        for (ProcessingRecipe recipe : cokeOven()) {
            assertEquals(StarterRecipeMaps.COKE_OVEN, recipe.recipeMapId(), recipe.id().toString());
            assertEquals(3600, recipe.durationTicks(), recipe.id().toString());
            assertEquals(1, recipe.itemInputs().size(), recipe.id().toString());
            assertEquals(1, recipe.outputs().size(), recipe.id().toString());
            assertEquals(1, recipe.outputChances().size(), recipe.id().toString());
            assertEquals(10000, recipe.outputChanceBasisPoints(0), recipe.id().toString());
            assertTrue(recipe.fluidInputs().isEmpty(), recipe.id().toString());
            assertEquals(1, recipe.fluidOutputs().size(), recipe.id().toString());
            // EUt 0, ELECTRICITY family pinned per the D081 zero-rate convention.
            assertEquals(0, recipe.energy().unitsPerTick(), recipe.id().toString());
            assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType());
            assertTrue(RecipeEnergyBinding.isEnergyTypeAccepted(CATALOG, recipe),
                recipe.id().toString());
        }
    }

    @Test
    void coalRowsAreLockedVerbatim() {
        // L776: nugget Coal 9 -> ingot CoalCoke 1, Creosote U2 = 500 mB, 3600 ticks.
        ProcessingRecipe nugget = find("coke_oven/coal_nugget");
        assertEquals(
            "gt6modern:coal/gt6modern:nugget:9",
            variant(nugget.itemInputs().getFirst().variant()) + ":" + nugget.itemInputs().getFirst().itemCount()
        );
        assertEquals(
            List.of(new FluidVolume(CREOSOTE, 500)),
            nugget.fluidOutputs()
        );
        assertEquals(
            "gt6modern:coal_coke/gt6modern:ingot:1",
            variant(nugget.outputs().getFirst().variant()) + ":" + nugget.outputs().getFirst().itemCount()
        );
        // L779: ingot Coal 1; L781: crushed Coal 1; L782: crushedTiny Coal 9.
        assertEquals("gt6modern:coal/gt6modern:ingot:1",
            inputVariant("coke_oven/coal_ingot"));
        assertEquals("gt6modern:coal/gt6modern:crushed:1",
            inputVariant("coke_oven/coal_crushed"));
        assertEquals("gt6modern:coal/gt6modern:crushed_tiny:9",
            inputVariant("coke_oven/coal_crushed_tiny"));
    }

    @Test
    void ligniteRowsProduceSevenHundredFiftyMillibucketsCreosote() {
        // Lignite family: Creosote 3*U4 = 750 mB per unit, LigniteCoke ingot output.
        for (String path : List.of(
                "coke_oven/lignite_nugget", "coke_oven/lignite_ingot",
                "coke_oven/lignite_crushed", "coke_oven/lignite_crushed_tiny")
        ) {
            ProcessingRecipe recipe = find(path);
            assertEquals(new FluidVolume(CREOSOTE, 750), recipe.fluidOutputs().getFirst(), path);
            assertEquals(
                "gt6modern:lignite_coke/gt6modern:ingot:1",
                variant(recipe.outputs().getFirst().variant()) + ":"
                    + recipe.outputs().getFirst().itemCount(),
                path
            );
        }
        assertEquals("gt6modern:lignite/gt6modern:nugget:9", inputVariant("coke_oven/lignite_nugget"));
        assertEquals("gt6modern:lignite/gt6modern:crushed_tiny:9",
            inputVariant("coke_oven/lignite_crushed_tiny"));
    }

    @Test
    void oilshaleRowsProduceTwoHundredFiftyMillibucketsOil() {
        // L807: dust Oilshale 1 -> dustTiny Asphalt 1, Oil U4 = 250 mB (legacy-name identity).
        ProcessingRecipe dust = find("coke_oven/oil_shale_dust");
        assertEquals(
            List.of(new FluidVolume(OIL, 250)),
            dust.fluidOutputs()
        );
        assertEquals(
            "gt6modern:asphalt/gt6modern:tiny_dust:1",
            variant(dust.outputs().getFirst().variant()) + ":" + dust.outputs().getFirst().itemCount()
        );
        // All seven Oilshale input prefixes over the processed-ore family share the values.
        for (ProcessingRecipe recipe : cokeOven()) {
            if (!recipe.itemInputs().getFirst().variant().materialId()
                    .equals(CoalFamilyMaterials.OIL_SHALE.id())) {
                continue;
            }
            assertEquals(new FluidVolume(OIL, 250), recipe.fluidOutputs().getFirst());
            assertEquals(
                "gt6modern:asphalt/gt6modern:tiny_dust:1",
                variant(recipe.outputs().getFirst().variant()) + ":"
                    + recipe.outputs().getFirst().itemCount()
            );
        }
        assertEquals("gt6modern:oil_shale/gt6modern:crushed_purified_tiny:9",
            inputVariant("coke_oven/oil_shale_crushed_purified_tiny"));
    }

    @Test
    void indexMatchesCoalAndRequiresTheCreosoteOutputCapacity() {
        RecipeIndex index = new RecipeIndex(cokeOven());
        MaterialFormStack coalCrushed = stack(
            CoalFamilyMaterials.COAL, StarterMaterialForms.CRUSHED, 1);

        Optional<ProcessingRecipe> matched = index.find(
            StarterRecipeMaps.COKE_OVEN,
            List.of(coalCrushed),
            List.of(),
            0
        );
        assertTrue(matched.isPresent());
        assertEquals("gt6modern:coke_oven/coal_crushed", matched.orElseThrow().id().toString());

        Optional<ProcessingRecipe> shortCount = index.find(
            StarterRecipeMaps.COKE_OVEN,
            List.of(stack(
                CoalFamilyMaterials.OIL_SHALE, StarterMaterialForms.CRUSHED_PURIFIED_TINY, 1)),
            List.of(),
            0
        );
        assertFalse(shortCount.isPresent(), "nine tiny items are consumed, one is not enough");

        Optional<ProcessingRecipe> wrongMap = index.find(
            StarterRecipeMaps.AUTOCLAVE,
            List.of(coalCrushed),
            List.of(),
            0
        );
        assertFalse(wrongMap.isPresent(), "the coke-oven rows do not leak into other maps");
    }

    private static String variant(MaterialFormVariant variant) {
        return variant.materialId() + "/" + variant.formId();
    }

    private static String inputVariant(String path) {
        return variant(find(path).itemInputs().getFirst().variant())
            + ":" + find(path).itemInputs().getFirst().itemCount();
    }

    private static ProcessingRecipe find(String path) {
        return cokeOven().stream()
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
