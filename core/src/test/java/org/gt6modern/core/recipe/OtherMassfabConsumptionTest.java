// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OtherMassfabRuleDefinitions;
import org.junit.jupiter.api.Test;

class OtherMassfabConsumptionTest {
    @Test
    void catalogBackedExpansionPreservesAllReachableFixedAndElementRecipes() {
        var recipes = OtherMassfabRuleDefinitions.all();
        assertEquals(908, recipes.size());
        assertEquals(recipes.size(), recipes.stream().map(UniversalProcessingRecipe::id).distinct().count());
        assertTrue(recipes.stream().allMatch(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.MASSFAB)
            && recipe.itemOutputs().isEmpty() && recipe.outputChances().isEmpty()
            && recipe.specialValue() == 0 && recipe.flags().equals(new RecipeFlags(false, true, true))));
        assertEquals(Set.of(898, 899, 900, 901, 902, 903, 904, 905, 906, 907, 908, 909, 910, 911),
            OtherMassfabRuleDefinitions.unavailableOptionalSourceLines());
    }

    @Test
    void nativeEnderAndElementMassConversionUseExactAmountsAndRates() {
        var dilithium = MaterialCatalog.loadDefault().resolveLegacySymbol("MT.Dilithium").orElseThrow().id();
        var dust = CatalogRecipeFormResolver.resolve(dilithium, "dust", 1).orElseThrow();
        var fixed = recipe("source_0918");
        assertEquals(List.of(ingredient(dust)), fixed.itemInputs());
        assertEquals("gt6modern:molten_ender_pearl", fixed.fluidOutputs().getFirst().fluidId().toString());
        assertEquals(720_000, fixed.fluidOutputs().getFirst().amountMb());
        assertEquals(10_368, fixed.durationTicks());
        assertEquals(0, fixed.selector());
        assertEquals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), fixed.energy());

        var iron = MaterialCatalog.loadDefault().resolveLegacySymbol("MT.Fe").orElseThrow().id();
        var ironDust = CatalogRecipeFormResolver.resolve(iron, "dust", 1).orElseThrow();
        var elementItem = recipe("source_0971/iron");
        assertEquals(List.of(ingredient(ironDust)), elementItem.itemInputs());
        assertEquals(7_340_032, elementItem.durationTicks());
        assertEquals(List.of(26L, 30L), elementItem.fluidOutputs().stream().map(value -> value.amountMb()).toList());
        assertEquals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 1), elementItem.energy());

        assertEquals("minecraft:iron_ingot", itemId(recipe("source_0972/iron").itemInputs().getFirst()));
        assertEquals("minecraft:gold_ingot", itemId(recipe("source_0972/gold").itemInputs().getFirst()));
        assertEquals("minecraft:gold_block", itemId(recipe("source_0978/gold").itemInputs().getFirst()));
        assertTrue(OtherMassfabRuleDefinitions.all().stream()
            .noneMatch(value -> value.id().toString().endsWith("source_0975/diamond")));
        assertTrue(OtherMassfabRuleDefinitions.all().stream()
            .noneMatch(value -> value.id().toString().endsWith("source_0981/emerald")));

        var elementGas = recipe("source_0985/hydrogen");
        assertEquals(materialUnit("MT.H", FluidPhase.GAS), elementGas.fluidInputs().getFirst().amountMb(),
            "MT.H.gas(U) uses the fluid catalog's material-unit amount, not 144 mB");
        assertEquals(1, elementGas.fluidOutputs().getFirst().amountMb());
    }

    private static UniversalProcessingRecipe recipe(String suffix) {
        return OtherMassfabRuleDefinitions.all().stream()
            .filter(value -> value.id().toString().endsWith(suffix)).findFirst().orElseThrow();
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }

    private static String itemId(RecipeIngredient ingredient) {
        return ((RecipeItemSelector.Item) ingredient.selector()).itemId().toString();
    }

    private static long materialUnit(String symbol, FluidPhase phase) {
        var material = MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
        return CompleteFluidCatalog.loadDefault().entries().stream()
            .filter(value -> value.materialId().equals(material.toString()) && value.phase() == phase)
            .findFirst().orElseThrow().amountPerMaterialUnitMb();
    }
}
