// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.generated.GeneratedReviewedGeneralizedRecipes;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OtherCokeOvenRuleDefinitions;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Consumer contract for the complete Other775-815 CokeOven family. */
class OtherCokeOvenConsumptionTest {
    private static final NamespacedId MATERIAL = NamespacedId.parse("gt6modern:material_id");
    private static final FluidId CREOSOTE = FluidId.parse("gt6modern:creosote");
    private static final FluidId OIL = FluidId.parse("gt6modern:oil");
    private static final Set<String> EXISTING_INPUTS = Set.of(
        "coal/nugget:9", "coal/ingot:1", "coal/crushed:1", "coal/crushed_tiny:9",
        "lignite/nugget:9", "lignite/ingot:1", "lignite/crushed:1", "lignite/crushed_tiny:9",
        "oil_shale/dust:1", "oil_shale/crushed:1", "oil_shale/crushed_tiny:9",
        "oil_shale/crushed_purified:1", "oil_shale/crushed_purified_tiny:9",
        "oil_shale/crushed_centrifuged:1", "oil_shale/crushed_centrifuged_tiny:9"
    );

    @Test
    void existingFifteenAndAdditionalTwentyFourFormOneDuplicateFreeFamily() {
        var existing = existingFifteen();
        var additional = OtherCokeOvenRuleDefinitions.additional24();
        assertEquals(15, existing.size());
        assertEquals(EXISTING_INPUTS, existing.stream().map(OtherCokeOvenConsumptionTest::inputKey)
            .collect(Collectors.toSet()), "The exclusion set is the reviewed Coal4/Lignite4/Oilshale7 slice");
        assertEquals(24, additional.size());

        var combined = new ArrayList<UniversalProcessingRecipe>(existing);
        combined.addAll(additional);
        assertEquals(39, combined.size());
        assertEquals(39, combined.stream().map(UniversalProcessingRecipe::id).collect(Collectors.toSet()).size(),
            "Existing and source-line recipe IDs must not collide");
        assertEquals(39, combined.stream().map(OtherCokeOvenConsumptionTest::inputKey)
            .collect(Collectors.toSet()).size(), "No already-reviewed semantic input may be registered twice");
        new UniversalRecipeIndex(combined);
    }

    @Test
    void fiveAndSixChunkOutputsRemainIndependentPhysicalSlots() {
        var purified = findAdditional(783);
        assertEquals(List.of(
            "coal_coke/chunk_gt:1", "coal_coke/chunk_gt:1", "coal_coke/chunk_gt:1",
            "coal_coke/chunk_gt:1", "coal_coke/chunk_gt:1"), outputKeys(purified));
        assertEquals(List.of(10000, 10000, 10000, 10000, 10000), purified.outputChances());

        var centrifuged = findAdditional(785);
        assertEquals(List.of(
            "coal_coke/chunk_gt:1", "coal_coke/chunk_gt:1", "coal_coke/chunk_gt:1",
            "coal_coke/chunk_gt:1", "coal_coke/chunk_gt:1", "coal_coke/chunk_gt:1"),
            outputKeys(centrifuged));
        assertEquals(List.of(10000, 10000, 10000, 10000, 10000, 10000), centrifuged.outputChances());
    }

    @Test
    void fluidAmountsUseTheCatalogMaterialUnitAndZeroElectricity() {
        var fluids = CompleteFluidCatalog.loadDefault();
        assertEquals(1000, fluids.resolveLegacyName("Creosote").orElseThrow().amountPerMaterialUnitMb());
        assertEquals(1000, fluids.resolveLegacyName("Oil").orElseThrow().amountPerMaterialUnitMb());
        assertEquals(List.of(new FluidVolume(CREOSOTE, 500)), findAll(775).fluidOutputs());
        assertEquals(List.of(new FluidVolume(CREOSOTE, 9000)), findAdditional(787).fluidOutputs());
        assertEquals(List.of(new FluidVolume(CREOSOTE, 13500)), findAdditional(803).fluidOutputs());
        assertEquals(List.of(new FluidVolume(OIL, 2250)), findAdditional(815).fluidOutputs());
        for (var recipe : OtherCokeOvenRuleDefinitions.all39()) {
            assertEquals(StarterRecipeMaps.COKE_OVEN, recipe.recipeMapId(), recipe.id().toString());
            assertEquals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), recipe.energy(),
                recipe.id().toString());
            assertEquals(RecipeFlags.LEGACY_DEFAULTS, recipe.flags(), recipe.id().toString());
            assertTrue(recipe.fluidInputs().isEmpty(), recipe.id().toString());
            assertEquals(1, recipe.fluidOutputs().size(), recipe.id().toString());
        }
    }

    @Test
    void universalMatcherConsumesTheExactSourceItemCount() {
        var recipe = findAdditional(784);
        var input = catalogInput("coal", "crushed_purified_tiny", 9);
        var match = UniversalRecipeMatcher.match(recipe, List.of(input), List.of()).orElseThrow();
        assertEquals(List.of(new RecipeItemAllocation(0, 0, 9)), match.itemAllocations());
        assertEquals(List.of(), match.consumedFluids());
        assertFalse(UniversalRecipeMatcher.match(recipe,
            List.of(catalogInput("coal", "crushed_purified_tiny", 8)), List.of()).isPresent());

        var indexed = new UniversalRecipeIndex(OtherCokeOvenRuleDefinitions.additional24())
            .findMachineDriven(StarterRecipeMaps.COKE_OVEN, 0,
                List.of(catalogInput("coal", "crushed_purified", 1)), List.of(), 0);
        assertTrue(indexed.isPresent(), "A zero-electricity CokeOven must be machine-matchable at rate zero");
        assertEquals(5, indexed.orElseThrow().recipe().itemOutputs().size());
    }

    @Test
    void coalGemUsesItsVanillaOverrideInsteadOfAnUnavailableCatalogForm() {
        var recipe = findAll(775);
        assertEquals(new RecipeItemSelector.Item(NamespacedId.parse("minecraft:coal"), Map.of()),
            recipe.itemInputs().getFirst().selector());
        var coal = new RecipeItemStack(NamespacedId.parse("minecraft:coal"), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
        assertTrue(UniversalRecipeMatcher.match(recipe, List.of(coal), List.of()).isPresent());
    }

    private static List<UniversalProcessingRecipe> existingFifteen() {
        return GeneratedReviewedGeneralizedRecipes.all().stream()
            .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.COKE_OVEN))
            .map(OtherCokeOvenConsumptionTest::adapt)
            .toList();
    }

    private static UniversalProcessingRecipe adapt(ProcessingRecipe recipe) {
        return new UniversalProcessingRecipe(recipe.id(), recipe.recipeMapId(),
            recipe.itemInputs().stream().map(input -> new RecipeIngredient(
                new RecipeItemSelector.Material(input.variant()), input.itemCount())).toList(),
            recipe.outputs().stream().map(OtherCokeOvenConsumptionTest::physical).toList(),
            recipe.outputChances(), recipe.fluidInputs(), recipe.fluidOutputs(), recipe.durationTicks(),
            recipe.energy(), recipe.specialValue(), recipe.flags());
    }

    private static RecipeItemStack physical(MaterialFormStack stack) {
        var components = Map.of(MATERIAL, "\"" + stack.variant().materialId() + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_"
                + stack.variant().formId().value().path()), stack.itemCount(), Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.of(stack.variant()));
    }

    private static RecipeItemStack catalogInput(String material, String form, long count) {
        return CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }

    private static String inputKey(UniversalProcessingRecipe recipe) {
        var input = recipe.itemInputs().getFirst();
        return switch (input.selector()) {
            case RecipeItemSelector.Material selector -> selector.variant().materialId().value().path() + "/"
                + selector.variant().formId().value().path() + ":" + input.itemCount();
            case RecipeItemSelector.CatalogMaterial selector -> selector.materialId().value().path() + "/"
                + selector.formPath() + ":" + input.itemCount();
            case RecipeItemSelector.Item selector when selector.itemId().toString().equals("minecraft:coal") ->
                "coal/gem:" + input.itemCount();
            default -> throw new AssertionError("Unexpected CokeOven selector " + input.selector());
        };
    }

    private static List<String> outputKeys(UniversalProcessingRecipe recipe) {
        return recipe.itemOutputs().stream().map(output -> {
            String material = output.components().get(MATERIAL);
            assertTrue(material != null && material.startsWith("\"gt6modern:") && material.endsWith("\""));
            return material.substring("\"gt6modern:".length(), material.length() - 1) + "/"
                + MaterialFormKeys.formPathOf(output.itemId().path()) + ":" + output.itemCount();
        }).toList();
    }

    private static UniversalProcessingRecipe findAll(int line) {
        return find(OtherCokeOvenRuleDefinitions.all39(), line);
    }

    private static UniversalProcessingRecipe findAdditional(int line) {
        return find(OtherCokeOvenRuleDefinitions.additional24(), line);
    }

    private static UniversalProcessingRecipe find(List<UniversalProcessingRecipe> recipes, int line) {
        String id = "gt6modern:f04/other/coke_oven/source_%04d".formatted(line);
        return recipes.stream().filter(recipe -> recipe.id().toString().equals(id)).findFirst().orElseThrow();
    }
}
