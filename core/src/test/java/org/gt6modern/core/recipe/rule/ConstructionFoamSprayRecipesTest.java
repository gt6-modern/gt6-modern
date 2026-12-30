// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class ConstructionFoamSprayRecipesTest {
    @Test void allColorsUseExactFluidVolumesAndFullCanIdentities() {
        String[] colors = {"black", "red", "green", "brown", "blue", "purple", "cyan", "lightgray",
            "gray", "pink", "lime", "yellow", "lightblue", "magenta", "orange", "white"};
        var fluids = org.gt6modern.core.fluid.CompleteFluidCatalog.loadDefault();
        for (int i = 0; i < colors.length; i++) {
            for (boolean owned : List.of(false, true)) {
                var recipe = at((owned ? "owned/" : "foam/") + colors[i]);
                assertEquals("gt6modern:standalone_multi_item_random_tools_" + ((owned ? 1132 : 1100) + 2 * i),
                    recipe.itemOutputs().getFirst().itemId().toString());
                assertEquals(List.of(new FluidVolume(fluids.resolveLegacyName(
                    "cfoam." + (owned ? "owned." : "") + colors[i]).orElseThrow().id(), 25_600)), recipe.fluidInputs());
                assertEquals(1, recipe.itemInputs().size());
            }
        }
    }

    @Test void acidsAndEveryAvailableSilicaFormPreserveSourceAmounts() {
        for (String acid : List.of("sulfuricacid", "nitricacid")) {
            var recipe = at("remover/" + acid);
            assertEquals(16_000, recipe.fluidInputs().getFirst().amountMb());
            assertEquals("gt6modern:standalone_multi_item_random_tools_1196", recipe.itemOutputs().getFirst().itemId().toString());
        }
        for (String sand : List.of("sand", "red_sand")) {
            var recipe = at("hardener/" + sand);
            assertEquals(7, recipe.itemInputs().getFirst().itemCount());
            assertEquals(NamespacedId.parse("minecraft:" + sand), ((RecipeItemSelector.Item) recipe.itemInputs().getFirst().selector()).itemId());
        }
        int forms = 0;
        for (var silica : RuleMaterialProfiles.members("SiO2")) {
            for (String form : List.of("dust", "block_dust")) {
                long count = form.equals("dust") ? 63 : 7;
                var stack = CatalogRecipeFormResolver.resolve(silica.materialId(), form, count);
                if (stack.isEmpty()) continue;
                forms++;
                var recipe = at("hardener/" + silica.materialId().value().path() + "/" + form);
                assertEquals(count, recipe.itemInputs().getFirst().itemCount());
                assertTrue(recipe.itemInputs().getFirst().selector().matches(stack.orElseThrow(), false));
                assertTrue(recipe.fluidInputs().isEmpty());
                assertEquals("gt6modern:standalone_multi_item_random_tools_1198", recipe.itemOutputs().getFirst().itemId().toString());
            }
        }
        assertTrue(forms > 0);
        assertEquals(36 + forms, ConstructionFoamSprayRecipes.all().size());
    }

    @Test void realMatcherConsumesInputsAndRejectsMissingCanShortFluidAndWrongFluid() {
        var recipes = ConstructionFoamSprayRecipes.all();
        assertEquals(recipes.size(), recipes.stream().map(UniversalProcessingRecipe::id).distinct().count());
        for (var recipe : recipes) {
            assertEquals(StarterRecipeMaps.CANNER, recipe.recipeMapId());
            assertEquals(256, recipe.durationTicks());
            assertEquals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), recipe.energy());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            var items = recipe.itemInputs().stream().map(ConstructionFoamSprayRecipesTest::physical).toList();
            var match = UniversalRecipeMatcher.match(recipe, items, recipe.fluidInputs()).orElseThrow();
            assertEquals(items.stream().mapToLong(RecipeItemStack::itemCount).sum(),
                match.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
            assertEquals(recipe.fluidInputs(), match.consumedFluids());
            var withoutCan = items.stream().filter(i -> !i.itemId().toString().endsWith("_999")).toList();
            assertTrue(UniversalRecipeMatcher.match(recipe, withoutCan, recipe.fluidInputs()).isEmpty());
            if (!recipe.fluidInputs().isEmpty()) {
                var fluid = recipe.fluidInputs().getFirst();
                assertTrue(UniversalRecipeMatcher.match(recipe, items,
                    List.of(new FluidVolume(fluid.fluidId(), fluid.amountMb() - 1))).isEmpty());
                assertTrue(UniversalRecipeMatcher.match(recipe, items,
                    List.of(new FluidVolume(FluidId.parse("minecraft:water"), 100_000))).isEmpty());
            } else {
                var shortItems = new java.util.ArrayList<>(items);
                var first = items.getFirst();
                shortItems.set(0, new RecipeItemStack(first.itemId(), first.itemCount() - 1, first.tags(),
                    first.components(), first.componentPatch(), first.materialForm()));
                assertTrue(UniversalRecipeMatcher.match(recipe, shortItems, List.of()).isEmpty());
            }
        }
    }
    private static UniversalProcessingRecipe at(String suffix) {
        return ConstructionFoamSprayRecipes.all().stream().filter(r -> r.id().value().path()
            .equals("b04/foam_spray/" + suffix)).findFirst().orElseThrow();
    }
    private static RecipeItemStack physical(RecipeIngredient ingredient) {
        if (ingredient.selector() instanceof RecipeItemSelector.CatalogMaterial m)
            return CatalogRecipeFormResolver.resolve(m.materialId(), m.formPath(), ingredient.itemCount()).orElseThrow();
        var item = (RecipeItemSelector.Item) ingredient.selector();
        return new RecipeItemStack(item.itemId(), ingredient.itemCount(), Set.of(), item.components(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
