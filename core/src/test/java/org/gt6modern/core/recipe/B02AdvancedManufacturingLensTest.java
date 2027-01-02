// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OtherEarlyMachineRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class B02AdvancedManufacturingLensTest {
    @Test void nativeSourceLensesMatchWithoutTagsAndAreNeverConsumed() {
        var variants = OtherEarlyMachineRuleDefinitions.all().stream()
            .filter(r -> r.id().value().path().contains("/native_lens/")).toList();
        assertFalse(variants.isEmpty());
        assertEquals(java.util.Set.of(30401, 30402, 30403, 30404, 30001, 30003, 30005), variants.stream().map(r ->
            Integer.parseInt(r.itemOutputs().getFirst().itemId().path().replace("standalone_multi_item_technological_", "")))
            .collect(java.util.stream.Collectors.toSet()));
        for (var recipe : variants) {
            var input = B02AdvancedManufacturingRecipesTest.physical(recipe.itemInputs().getFirst());
            var lens = B02AdvancedManufacturingRecipesTest.physical(recipe.itemInputs().get(1));
            assertTrue(lens.tags().isEmpty());
            assertEquals(0, recipe.itemInputs().get(1).itemCount());
            var match = UniversalRecipeMatcher.match(recipe, List.of(input, lens), List.of()).orElseThrow();
            assertEquals(0, match.itemAllocations().stream().filter(a -> a.ingredientIndex() == 1).findFirst().orElseThrow().consumedCount());
            assertTrue(UniversalRecipeMatcher.match(recipe, List.of(input), List.of()).isEmpty());
            assertTrue(UniversalRecipeMatcher.match(recipe, List.of(input,
                B02AdvancedManufacturingRecipesTest.item("gt6modern:form_lens", 1)), List.of()).isEmpty(), "missing material component must reject");
        }
    }

    @Test void colorAndMaterialAreNotInferredFromSharedLensCarrier() {
        var emerald = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("emerald"), "lens", 1).orElseThrow();
        var ruby = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("ruby"), "lens", 1).orElseThrow();
        var blue = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("sapphire"), "lens", 1).orElseThrow();
        for (int line : List.of(149, 151, 153, 154, 158, 159, 160)) {
            var routes = OtherEarlyMachineRuleDefinitions.all().stream().filter(r ->
                r.id().value().path().contains("source_%04d/".formatted(line))
                    && r.id().value().path().contains("/native_lens/")).toList();
            var input = B02AdvancedManufacturingRecipesTest.physical(routes.getFirst().itemInputs().getFirst());
            assertTrue(routes.stream().anyMatch(r -> UniversalRecipeMatcher.match(r,
                List.of(input, line < 158 ? emerald : ruby), List.of()).isPresent()));
            assertTrue(routes.stream().noneMatch(r -> UniversalRecipeMatcher.match(r,
                List.of(input, line < 158 ? ruby : emerald), List.of()).isPresent()));
            assertTrue(routes.stream().noneMatch(r -> UniversalRecipeMatcher.match(r, List.of(input, blue), List.of()).isPresent()));
        }
    }

    @Test void eachGreenCrystalTagRouteHasEveryDeclaredNativeCatalystWithoutExpandingItsInputs() {
        var all = OtherEarlyMachineRuleDefinitions.all();
        var rubyLenses = all.stream()
            .filter(r -> r.id().value().path().contains("source_0154/ruby/native_lens/"))
            .map(r -> r.itemInputs().get(1).selector()).collect(java.util.stream.Collectors.toSet());
        assertFalse(rubyLenses.isEmpty());
        for (int line : List.of(149, 151, 153)) {
            var family = all.stream().filter(r -> r.id().value().path().contains("source_%04d/".formatted(line))).toList();
            var tags = family.stream().filter(r -> !r.id().value().path().contains("/native_lens/")).toList();
            assertFalse(tags.isEmpty());
            for (var tag : tags) {
                var variants = family.stream().filter(r -> r.id().value().path().startsWith(tag.id().value().path()+"/native_lens/")).toList();
                assertEquals(rubyLenses,variants.stream().map(r -> r.itemInputs().get(1).selector())
                    .collect(java.util.stream.Collectors.toSet()));
                for (var variant : variants) {
                    assertEquals(tag.itemInputs().getFirst(),variant.itemInputs().getFirst());
                    assertEquals(tag.itemOutputs(),variant.itemOutputs());
                    assertEquals(tag.energy(),variant.energy());
                    assertEquals(tag.durationTicks(),variant.durationTicks());
                    assertEquals(0,variant.itemInputs().get(1).itemCount());
                }
            }
            assertEquals(tags.size()*rubyLenses.size(),family.size()-tags.size());
        }
    }

    @Test void eachStandardRedWiringTagRouteKeepsItsInputsAndAllDeclaredNativeCatalysts() {
        var all = OtherEarlyMachineRuleDefinitions.all();
        var platinumLenses = all.stream()
            .filter(r -> r.id().value().path().contains("source_0160/platinum/native_lens/"))
            .map(r -> r.itemInputs().get(1).selector()).collect(java.util.stream.Collectors.toSet());
        assertFalse(platinumLenses.isEmpty());
        for (int line : List.of(158, 159)) {
            var family = all.stream().filter(r -> r.id().value().path().contains("source_%04d/".formatted(line))).toList();
            var tags = family.stream().filter(r -> !r.id().value().path().contains("/native_lens/")).toList();
            assertFalse(tags.isEmpty());
            for (var tag : tags) {
                var variants = family.stream().filter(r -> r.id().value().path().startsWith(tag.id().value().path() + "/native_lens/")).toList();
                assertEquals(platinumLenses, variants.stream().map(r -> r.itemInputs().get(1).selector())
                    .collect(java.util.stream.Collectors.toSet()));
                for (var variant : variants) {
                    assertEquals(tag.itemInputs().getFirst(), variant.itemInputs().getFirst());
                    assertEquals(tag.itemOutputs(), variant.itemOutputs());
                    assertEquals(tag.energy(), variant.energy());
                    assertEquals(tag.durationTicks(), variant.durationTicks());
                    assertEquals(0, variant.itemInputs().get(1).itemCount());
                }
            }
            assertEquals(tags.size() * platinumLenses.size(), family.size() - tags.size());
        }
    }

    @Test void originalTagRoutesAndIdsRemainUnchanged() {
        for (var pair : Map.of("0154/ruby", "green", "0160/platinum", "red").entrySet()) {
            var id = RecipeId.gt6Modern("f04/other_early/laser_engraver/source_" + pair.getKey());
            var original = OtherEarlyMachineRuleDefinitions.all().stream().filter(r -> r.id().equals(id)).findFirst().orElseThrow();
            assertEquals(new RecipeIngredient(new RecipeItemSelector.Tag(NamespacedId.parse("c:lenses/" + pair.getValue()), Map.of()), 0), original.itemInputs().get(1));
        }
    }
}
