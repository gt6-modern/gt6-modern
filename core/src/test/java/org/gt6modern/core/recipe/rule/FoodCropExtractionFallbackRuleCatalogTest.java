// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodCropExtractionFallbackRuleCatalog} (zero test references): the
 * Crops extraction, fallback and distillation routes, driven through the real registration path. */
class FoodCropExtractionFallbackRuleCatalogTest {
    private static Map<RecipeId, UniversalProcessingRecipe> run(String legacyName) {
        var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_crop_item"), 1,
                Set.of(FoodCropRuleCatalog.tag(legacyName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropExtractionFallbackRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe at(Map<RecipeId, UniversalProcessingRecipe> recipes, String marker) {
        return recipes.entrySet().stream().filter(entry -> entry.getKey().value().path().contains(marker))
                .map(Map.Entry::getValue).findFirst()
                .orElseThrow(() -> new AssertionError("missing row " + marker));
    }

    @Test
    void flaxYieldsTheSqueezerAndJuicerExtractionPair() {
        var recipes = run("cropFlax");
        assertEquals(2, recipes.size());
        UniversalProcessingRecipe squeezer = at(recipes, "f05_crop_l318");
        UniversalProcessingRecipe juicer = at(recipes, "f05_crop_l319");
        assertEquals(StarterRecipeMaps.SQUEEZER, squeezer.recipeMapId());
        assertEquals(StarterRecipeMaps.JUICER, juicer.recipeMapId());
        assertEquals(FluidId.gt6Modern("lubricant"), squeezer.fluidOutputs().get(0).fluidId());
        assertEquals(30L, squeezer.fluidOutputs().get(0).amountMb());
        assertEquals(20L, juicer.fluidOutputs().get(0).amountMb());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12100"),
                squeezer.itemOutputs().get(0).itemId());
        assertEquals(List.of(3000), squeezer.outputChances());
        assertEquals(List.of(4000), juicer.outputChances());
        assertEquals(16L, squeezer.durationTicks());
        assertEquals(16L, squeezer.energy().unitsPerTick());
    }

    @Test
    void ivyAddsTheUnconditionalDistillationRoute() {
        var recipes = run("cropIvy");
        assertEquals(3, recipes.size(), "squeezer, juicer and distillation");
        UniversalProcessingRecipe distillation = at(recipes, "f05_crop_l338");
        assertEquals(StarterRecipeMaps.DISTILLERY, distillation.recipeMapId());
        assertEquals(1, distillation.fluidInputs().size());
        assertEquals(FluidId.gt6Modern("potion_awkward"), distillation.fluidInputs().get(0).fluidId());
        assertEquals(750L, distillation.fluidInputs().get(0).amountMb());
        assertEquals(FluidId.gt6Modern("potion_poison"), distillation.fluidOutputs().get(0).fluidId());
        assertEquals(48L, distillation.durationTicks());
        assertEquals(750L, distillation.fluidOutputs().get(0).amountMb(),
            "Crops L338 outputs 750 mB of poison");
        assertEquals(StarterEnergyTypes.HEAT, distillation.energy().energyType());
        assertEquals(16L, distillation.energy().unitsPerTick());
    }

    @Test
    void candleAliasYieldsTheCandleberryExtractionPair() {
        // Crops L341-342 read cropCandle, the alias LoaderOreDictReRegistrations.java:843 gives
        // Candleberry (MultiItemFood.java:403 cropCandleberry); FoodItemTagBindings carries the tag.
        var recipes = run("cropCandle");
        assertEquals(2, recipes.size());
        UniversalProcessingRecipe squeezer = at(recipes, "f05_crop_l341");
        UniversalProcessingRecipe juicer = at(recipes, "f05_crop_l342");
        assertEquals(StarterRecipeMaps.SQUEEZER, squeezer.recipeMapId());
        assertEquals(StarterRecipeMaps.JUICER, juicer.recipeMapId());
        assertEquals(FluidId.gt6Modern("juice"), squeezer.fluidOutputs().get(0).fluidId());
        assertEquals(25L, squeezer.fluidOutputs().get(0).amountMb());
        assertEquals(20L, juicer.fluidOutputs().get(0).amountMb());
        assertEquals(List.of(10000), squeezer.outputChances());
        assertEquals(List.of(10000), juicer.outputChances());
    }

    @Test
    void unrelatedTagDoesNotTriggerTheseRoutes() {
        var recipes = run("cropRice");
        for (String marker : List.of("f05_crop_l318", "f05_crop_l319", "f05_crop_l338")) {
            assertTrue(recipes.keySet().stream().noneMatch(id -> id.value().path().contains(marker)),
                    "cropRice must not trigger any of the flax/ivy routes: " + marker);
        }
    }

    /** A registration that carries reviewed material data, which the crop/flower rows suppress. */
    private static Map<RecipeId, UniversalProcessingRecipe> runWithMaterialData(String legacyName) {
        var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_crop_item"), 1,
            Set.of(FoodCropRuleCatalog.tag(legacyName)),
            Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:x\""),
            RecipeComponentPatch.EMPTY, Optional.empty());
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropExtractionFallbackRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    @Test
    void everyFallbackRowProducesItsExactShredAndMortarPair() {
        record Expected(int remains, int shredChance, int mortarChance, int shredLine, int mortarLine) {}
        Map<String, Expected> expected = Map.of(
            "crop", new Expected(1, 9000, 4500, 886, 887),
            "flower", new Expected(1, 4000, 2000, 900, 901),
            "treeLeaves", new Expected(1, 6000, 3000, 912, 913),
            "treeSapling", new Expected(2, 6000, 3000, 923, 924));
        for (var entry : expected.entrySet()) {
            var recipes = run(entry.getKey());
            var shred = at(recipes, "f05_crop_l" + entry.getValue().shredLine());
            var mortar = at(recipes, "f05_crop_l" + entry.getValue().mortarLine());
            assertEquals(StarterRecipeMaps.SHREDDER, shred.recipeMapId(), entry.getKey());
            assertEquals(StarterRecipeMaps.MORTAR, mortar.recipeMapId(), entry.getKey());
            assertEquals(StarterEnergyTypes.KINETIC_ROTATION, shred.energy().energyType(), entry.getKey());
            assertEquals(StarterEnergyTypes.KINETIC_PUSH, mortar.energy().energyType(), entry.getKey());
            assertEquals(List.of(entry.getValue().shredChance()), shred.outputChances(), entry.getKey());
            assertEquals(List.of(entry.getValue().mortarChance()), mortar.outputChances(), entry.getKey());
            for (var recipe : List.of(shred, mortar)) {
                assertEquals(1L, recipe.itemInputs().get(0).itemCount(), entry.getKey());
                assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12100"),
                    recipe.itemOutputs().get(0).itemId(), entry.getKey());
                assertEquals(entry.getValue().remains(), recipe.itemOutputs().get(0).itemCount(),
                    entry.getKey());
            }
        }
    }

    @Test
    void reviewedMaterialDataSuppressesOnlyTheRowsThatDeclareIt() {
        assertEquals(0, runWithMaterialData("crop").size(),
            "Crops L886 suppresses rows whose input already carries reviewed material data");
        assertEquals(0, runWithMaterialData("flower").size(), "Crops L900 suppresses likewise");
        assertEquals(2, runWithMaterialData("treeLeaves").size(),
            "Crops L912 does not declare suppression");
        assertEquals(2, runWithMaterialData("treeSapling").size(),
            "Crops L923 does not declare suppression");
    }
}
