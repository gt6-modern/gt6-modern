// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodMaterialItems;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropBaleDryingRuleTest {
    @Test
    void sixGrainBalesKeepTheirSourceShreddingAndDryingPairs() {
        for (var site : List.of(
                new Site("baleRice", "rice", 12000, 360, 180),
                new Site("baleOats", "oat", 12000, 360, 180),
                new Site("baleAbyssalOats", "abyssal_oat", 12001, 90, 45),
                new Site("baleBarley", "barley", 12000, 360, 180),
                new Site("baleRye", "rye", 12000, 360, 180),
                new Site("baleWheat", "wheat", 12000, 360, 180))) {
            var input = item("example:" + site.name().toLowerCase(java.util.Locale.ROOT), site.name(), 1);
            var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(input)));

            var shredded = index.find(StarterRecipeMaps.SHREDDER, 0, List.of(input), List.of(),
                StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow().recipe();
            assertEquals(144, shredded.durationTicks());
            assertEquals(List.of(material(site.material(), "dust", 9),
                item("gt6modern:standalone_multi_item_food_" + site.grass(), null, 9)),
                shredded.itemOutputs());

            var dried = index.find(StarterRecipeMaps.DRYING, 0, List.of(input), List.of(),
                StarterEnergyTypes.HEAT, 16).orElseThrow().recipe();
            assertEquals(site.dryingTicks(), dried.durationTicks());
            assertEquals(List.of(baleDry()), dried.itemOutputs());
            assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("distilled_water"), site.distilled())),
                dried.fluidOutputs());
        }
    }

    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }

    private static RecipeItemStack baleDry() {
        var components = Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"1\"}");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:bale_grass"), 1, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack item(String id, String tag, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count,
            tag == null ? Set.of() : Set.of(FoodCropRuleCatalog.tag(tag)),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private record Site(String name, String material, int grass, int dryingTicks, int distilled) {}
}
