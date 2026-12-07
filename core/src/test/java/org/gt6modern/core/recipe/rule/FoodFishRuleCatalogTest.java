// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodFishRuleCatalog} (zero test references): the Food L400-413 fish
 * Squeezer/Juicer rows built from the vanilla item-data bindings. */
class FoodFishRuleCatalogTest {
    private static final Set<NamespacedId> FISH = Set.of(NamespacedId.parse("minecraft:cod"),
            NamespacedId.parse("minecraft:salmon"), NamespacedId.parse("minecraft:tropical_fish"),
            NamespacedId.parse("minecraft:pufferfish"));

    private static UniversalProcessingRecipe codOn(boolean juicer) {
        return FoodFishRuleCatalog.all().stream()
                .filter(recipe -> recipe.id().value().path().contains("f05_fish_cod"))
                .filter(recipe -> recipe.recipeMapId().equals(
                        juicer ? StarterRecipeMaps.JUICER : StarterRecipeMaps.SQUEEZER))
                .findFirst().orElseThrow(() -> new AssertionError("missing cod recipe"));
    }

    @Test
    void eachVanillaFishYieldsASqueezerAndJuicerRow() {
        List<UniversalProcessingRecipe> recipes = FoodFishRuleCatalog.all();
        assertEquals(8, recipes.size(), "four fish times two machines");
        Set<String> ids = new HashSet<>();
        Set<NamespacedId> seenFish = new HashSet<>();
        for (UniversalProcessingRecipe recipe : recipes) {
            assertTrue(ids.add(recipe.id().value().path()), "duplicate id " + recipe.id().value().path());
            assertTrue(recipe.recipeMapId().equals(StarterRecipeMaps.SQUEEZER)
                    || recipe.recipeMapId().equals(StarterRecipeMaps.JUICER));
            assertEquals(1, recipe.itemInputs().size());
            var selector = recipe.itemInputs().get(0).selector();
            assertTrue(selector instanceof RecipeItemSelector.Item, "fish input must be an item selector");
            seenFish.add(((RecipeItemSelector.Item) selector).itemId());
            assertTrue(recipe.itemOutputs().get(0).itemId().equals(NamespacedId.parse("gt6modern:form_dust"))
                    || recipe.itemOutputs().get(0).itemId().namespace().equals("gt6modern"),
                    recipe.itemOutputs().get(0).itemId().toString());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(32L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertEquals(1, recipe.fluidOutputs().size());
            assertEquals(FluidId.gt6Modern("fish_oil"), recipe.fluidOutputs().get(0).fluidId());
        }
        assertEquals(8, ids.size());
        assertEquals(FISH, seenFish);
        for (NamespacedId fish : FISH) {
            assertEquals(2, FoodFishRuleCatalog.all().stream()
                    .filter(recipe -> recipe.itemInputs().get(0).selector() instanceof RecipeItemSelector.Item item
                            && item.itemId().equals(fish))
                    .count(), fish.toString());
        }
    }

    @Test
    void juicerHalvesTheOilYield() {
        assertEquals(2000L, codOn(false).fluidOutputs().get(0).amountMb(), "squeezer keeps the full oil");
        assertEquals(1000L, codOn(true).fluidOutputs().get(0).amountMb(), "juicer halves the oil");
    }

    @Test
    void everyRecipeHasASourceBinding() {
        Map<RecipeId, FoodRecipeSource> sources = FoodFishRuleCatalog.sources();
        assertEquals(FoodFishRuleCatalog.all().size(), sources.size());
        for (UniversalProcessingRecipe recipe : FoodFishRuleCatalog.all()) {
            assertTrue(sources.containsKey(recipe.id()), "missing source for " + recipe.id().value().path());
        }
    }

    /** fish|map|input count|solid output(s)|fluid output(s)|energy type|units per tick|duration. */
    private static final List<String> EXPECTED = List.of(
        "cod|squeezer|1|gt6modern:form_dustx1|gt6modern:fish_oil@2000|gt6modern:kinetic_push|16|32",
        "cod|juicer|1|gt6modern:form_dustx1|gt6modern:fish_oil@1000|gt6modern:kinetic_push|16|32",
        "salmon|squeezer|1|gt6modern:form_dustx1|gt6modern:fish_oil@4000|gt6modern:kinetic_push|16|32",
        "salmon|juicer|1|gt6modern:form_dustx1|gt6modern:fish_oil@2000|gt6modern:kinetic_push|16|32",
        "tropical_fish|squeezer|1|gt6modern:form_dustx1|gt6modern:fish_oil@1000|gt6modern:kinetic_push|16|32",
        "tropical_fish|juicer|1|gt6modern:form_dustx1|gt6modern:fish_oil@500|gt6modern:kinetic_push|16|32",
        "pufferfish|squeezer|1|gt6modern:form_dust_smallx2|gt6modern:fish_oil@1000|gt6modern:kinetic_push|16|32",
        "pufferfish|juicer|1|gt6modern:form_dust_smallx2|gt6modern:fish_oil@500|gt6modern:kinetic_push|16|32"
        );

    @Test
    void everyFishMachinePairMatchesTheGoldenTable() {
        String previousKey = null;
        for (String row : EXPECTED) {
            String[] cells = row.split("\\|", -1);
            String key = cells[0] + "/" + cells[1];
            var recipe = FoodFishRuleCatalog.all().stream()
                .filter(candidate -> candidate.id().value().path().contains("f05_fish_" + cells[0]))
                .filter(candidate -> candidate.recipeMapId().value().path().equals(cells[1]))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing " + key));
            assertTrue(!key.equals(previousKey), "duplicate machine route " + key);
            previousKey = key;
            var selector = (RecipeItemSelector.Item) recipe.itemInputs().get(0).selector();
            assertEquals(NamespacedId.parse("minecraft:" + cells[0]), selector.itemId(), key);
            assertEquals(Long.parseLong(cells[2]), recipe.itemInputs().get(0).itemCount(), key);
            assertEquals(cells[3], recipe.itemOutputs().stream()
                .map(output -> output.itemId() + "x" + output.itemCount())
                .collect(java.util.stream.Collectors.joining(",")), "solid at " + key);
            assertEquals(cells[4], recipe.fluidOutputs().stream()
                .map(fluid -> fluid.fluidId() + "@" + fluid.amountMb())
                .collect(java.util.stream.Collectors.joining(",")), "oil at " + key);
            assertEquals(cells[5], recipe.energy().energyType().toString(), "energy type at " + key);
            assertEquals(Long.parseLong(cells[6]), recipe.energy().unitsPerTick(), key);
            assertEquals(Long.parseLong(cells[7]), recipe.durationTicks(), key);
            assertEquals(List.of(10000), recipe.outputChances(), key);
        }
    }

    @Test
    void eachVanillaFishRoutesToExactlyOneSqueezerAndOneJuicer() {
        for (NamespacedId fish : FISH) {
            Set<String> maps = FoodFishRuleCatalog.all().stream()
                .filter(recipe -> recipe.itemInputs().get(0).selector() instanceof RecipeItemSelector.Item item
                    && item.itemId().equals(fish))
                .map(recipe -> recipe.recipeMapId().value().path())
                .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
            assertEquals(new java.util.TreeSet<>(List.of("juicer", "squeezer")), maps,
                "machine routes for " + fish);
        }
    }
}
