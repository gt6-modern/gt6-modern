// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.B02AdvancedManufacturingRecipes;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class B02AdvancedManufacturingRecipesTest {
    @Test void exactFamiliesAmountsEnergyAndConsumption() {
        var all = B02AdvancedManufacturingRecipes.all();
        assertEquals(Set.of(11003, 11004, 11005, 11006, 30000, 30004, 30006, 30104, 30106, 30201, 30202, 30203, 30204, 30205, 30206, 30301, 30302, 30303, 30304, 30305, 30306, 30501, 30502, 30503, 30504),
            all.stream().map(r -> Integer.parseInt(r.itemOutputs().getFirst().itemId().path()
                .replace("standalone_multi_item_technological_", ""))).collect(java.util.stream.Collectors.toSet()));
        assertEquals(all.size(), all.stream().map(UniversalProcessingRecipe::id).distinct().count());
        for (var recipe : all) {
            int line = Integer.parseInt(recipe.id().value().path().split("/")[2].substring(7));
            boolean gasFill = line >= 398 && line <= 401;
            assertEquals(gasFill ? 128 : line == 613 || line == 616 || (line >= 767 && line <= 770) ? 16 : 64, recipe.durationTicks());
            boolean bath = line >= 720 && line <= 737;
            assertEquals(new EnergyRequirement(gasFill || bath ? StarterEnergyTypes.ELECTRICITY
                : StarterEnergyTypes.KINETIC_PUSH, bath ? 0 : 16), recipe.energy());
            assertEquals(new RecipeFlags(false, true, true), recipe.flags());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertEquals(0, recipe.selector());
            assertEquals(0, recipe.specialValue());
            var inputs = recipe.itemInputs().stream().map(B02AdvancedManufacturingRecipesTest::physical).toList();
            var match = UniversalRecipeMatcher.match(recipe, inputs, recipe.fluidInputs()).orElseThrow();
            assertEquals(recipe.itemInputs().stream().mapToLong(RecipeIngredient::itemCount).sum(),
                match.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
            assertEquals(recipe.fluidInputs(), match.consumedFluids());
            var shortItems = new java.util.ArrayList<>(inputs);
            shortItems.set(0, RecipeItemStack.emptySlot());
            assertTrue(UniversalRecipeMatcher.match(recipe, shortItems, recipe.fluidInputs()).isEmpty());
            assertTrue(UniversalRecipeMatcher.match(recipe,
                java.util.Collections.nCopies(inputs.size(), item("minecraft:dirt", 64)), recipe.fluidInputs()).isEmpty());
        }
        assertEquals(List.of(1L, 4L), at(691).itemInputs().stream().map(RecipeIngredient::itemCount).toList());
        assertEquals(List.of(new FluidVolume(FluidId.parse("gt6modern:molten_soldering_alloy"), 72)), at(737).fluidInputs());
        assertEquals(List.of(new FluidVolume(FluidId.parse("gt6modern:helium_neon"), 1000)), at(401).fluidInputs());
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("argon"), 1000)), at(398).fluidInputs());
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("krypton"), 1000)), at(399).fluidInputs());
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("xenon"), 1000)), at(400).fluidInputs());
    }

    @Test void sourceUltimatePartRequiresTheThreeDifferentMaterialsAndFourPartsForBoard() {
        var part = at(616);
        assertEquals(List.of("gt6modern:platinum/wire_fine", "gt6modern:signalum/wire_fine",
            "gt6modern:redstone_alloy/plate_gem_tiny"), part.itemInputs().stream().map(i -> {
                var m = (RecipeItemSelector.CatalogMaterial) i.selector();
                return m.materialId() + "/" + m.formPath();
            }).toList());
        var board = at(691);
        assertTrue(UniversalRecipeMatcher.match(board, List.of(
            item("gt6modern:standalone_multi_item_technological_30006", 1),
            item("gt6modern:standalone_multi_item_technological_30106", 3)), List.of()).isEmpty());
        var actual = part.itemInputs().stream().map(B02AdvancedManufacturingRecipesTest::physical).toList();
        assertTrue(UniversalRecipeMatcher.match(part, List.of(actual.getFirst(), actual.getFirst(), actual.get(2)), List.of()).isEmpty());
    }

    @Test void everySupportedSourcePlasticAndSilicaPairIsPublished() {
        long pairs = 0;
        for (var plastic : RuleMaterialProfiles.members("Plastic")) {
            var plate = CatalogRecipeFormResolver.resolve(plastic.materialId(), "plate", 1);
            if (plate.isEmpty()) continue;
            for (var silica : RuleMaterialProfiles.members("SiO2")) {
                var dust = CatalogRecipeFormResolver.resolve(silica.materialId(), "dust", 1);
                if (dust.isEmpty()) continue;
                pairs++;
                assertTrue(B02AdvancedManufacturingRecipes.all().stream()
                    .filter(r -> r.id().value().path().contains("source_0551/"))
                    .anyMatch(r -> UniversalRecipeMatcher.match(r, List.of(plate.orElseThrow(), dust.orElseThrow()), List.of()).isPresent()));
            }
        }
        assertTrue(pairs > 1);
        assertEquals(pairs, B02AdvancedManufacturingRecipes.all().stream()
            .filter(r -> r.id().value().path().contains("source_0551/")).count());
    }

    @Test void fluidInputsRejectWrongFluidAndOneMillibucketShort() {
        for (int line : List.of(398, 399, 400, 401, 730, 731, 736, 737)) {
            var r = at(line);
            var items = r.itemInputs().stream().map(B02AdvancedManufacturingRecipesTest::physical).toList();
            var fluid = r.fluidInputs().getFirst();
            assertTrue(UniversalRecipeMatcher.match(r, items, List.of(new FluidVolume(fluid.fluidId(), fluid.amountMb() - 1))).isEmpty());
            assertTrue(UniversalRecipeMatcher.match(r, items, List.of(new FluidVolume(FluidId.parse("minecraft:water"), 1000))).isEmpty());
        }
    }

    static UniversalProcessingRecipe at(int line) {
        return B02AdvancedManufacturingRecipes.all().stream()
            .filter(r -> r.id().value().path().contains("source_%04d/".formatted(line))).findFirst().orElseThrow();
    }
    static RecipeItemStack physical(RecipeIngredient ingredient) {
        if (ingredient.selector() instanceof RecipeItemSelector.CatalogMaterial m)
            return CatalogRecipeFormResolver.resolve(m.materialId(), m.formPath(), Math.max(1, ingredient.itemCount())).orElseThrow();
        var item = (RecipeItemSelector.Item) ingredient.selector();
        return new RecipeItemStack(item.itemId(), Math.max(1, ingredient.itemCount()), Set.of(), item.components(),
            new RecipeComponentPatch(item.components(), Set.of()), Optional.empty());
    }
    static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
