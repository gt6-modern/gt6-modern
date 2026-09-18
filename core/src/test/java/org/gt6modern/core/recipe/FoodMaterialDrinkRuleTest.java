// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTag;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FoodMaterialItems;
import org.gt6modern.core.recipe.rule.FoodMaterialRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodRecipeSource;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodMaterialDrinkRuleTest {
    @Test
    void sweetTeaAcceptsFourChippedSugarButOnlyOneNativeSugarDust() {
        // Food761-768: same one-unit material payment, source forms4/1/4/9;
        // dropping the item or treating every denomination as count1 permits free/cheap drinks.
        var index = new UniversalRecipeIndex(FoodMaterialRuleCatalog.all());
        var tea = List.of(new FluidVolume(FluidId.gt6Modern("tea"), 750));
        for (var payment : List.of(
                FoodMaterialItems.resolve(MaterialId.gt6Modern("sugar"), "gem_chipped", 4).orElseThrow(),
                FoodMaterialItems.resolve(MaterialId.gt6Modern("sugar"), "dust", 1).orElseThrow())) {
            var recipe = index.find(StarterRecipeMaps.MIXER, List.of(payment), tea,
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertEquals(48, recipe.durationTicks());
            assertTrue(recipe.itemOutputs().isEmpty());
            assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("sweettea"), 750)), recipe.fluidOutputs());
        }
        var insufficient = FoodMaterialItems.resolve(MaterialId.gt6Modern("sugar"), "gem_chipped", 3).orElseThrow();
        assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(insufficient), tea,
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(), tea, StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    @Test
    void everyMaterialDrinkSiteRetainsItsFormsAmountsAndRequiredInputs() {
        var index = new UniversalRecipeIndex(FoodMaterialRuleCatalog.all());
        int checked = 0;
        for (var site : List.of(
                new DrinkSite(747, "milk", "potion_darkcoffee", 750, "potion_coffee", 48),
                new DrinkSite(750, "peanut", "grcmilk_cream", 250, "peanutbutter", 64),
                new DrinkSite(753, "hazelnut", "chocolatecream", 250, "nutella", 64),
                new DrinkSite(756, "chocolate", "milk", 750, "potion_darkchocolatemilk", 48),
                new DrinkSite(757, "chocolate", "grcmilk_milk", 750, "potion_darkchocolatemilk", 48),
                new DrinkSite(758, "chocolate", "soymilk", 750, "potion_darkchocolatemilk", 48),
                new DrinkSite(759, "chocolate", "grcmilk_cream", 250, "chocolatecream", 64),
                new DrinkSite(762, "sugar", "potion_coffee", 750, "potion_cafeaulait", 48),
                new DrinkSite(763, "sugar", "potion_cafeaulait", 750, "potion_laitaucafe", 48),
                new DrinkSite(764, "sugar", "potion_darkcoffee", 750, "potion_darkcafeaulait", 48),
                new DrinkSite(765, "sugar", "potion_darkchocolatemilk", 750, "chocolatemilk", 48),
                new DrinkSite(766, "sugar", "binnie_juicelemon", 750, "potion_lemonade", 48),
                new DrinkSite(767, "sugar", "binnie_juicetomato", 750, "ketchup", 48),
                new DrinkSite(768, "sugar", "tea", 750, "sweettea", 48),
                new DrinkSite(772, "chili", "chillysauce", 750, "potion_hotsauce", 48))) {
            for (var form : forms(site.material())) {
                var payment = material(site.material(), form.name(), form.count());
                var fluids = List.of(fluid(site.input(), site.amount()));
                var recipe = index.find(StarterRecipeMaps.MIXER, List.of(payment), fluids,
                    StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
                assertEquals(Integer.toString(site.line()), source(recipe).legacyLines());
                assertEquals(List.of(new RecipeIngredient(FoodMaterialItems.selector(payment), form.count())),
                    recipe.itemInputs());
                assertEquals(fluids, recipe.fluidInputs());
                assertEquals(List.of(fluid(site.output(), site.amount())), recipe.fluidOutputs());
                assertEquals(site.ticks(), recipe.durationTicks());
                assertTrue(recipe.itemOutputs().isEmpty());
                assertTrue(recipe.outputChances().isEmpty());
                assertEquals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), recipe.energy());
                assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(payment), fluids,
                    StarterEnergyTypes.ELECTRICITY, 15).isEmpty());
                assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(payment), List.of(fluid(site.input(), site.amount() - 1)),
                    StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
                assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(), fluids,
                    StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
                if (form.name().equals("dust")) {
                    assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(material("salt", "dust", 1)), fluids,
                        StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
                }
                if (form.count() > 1) {
                    assertTrue(index.find(StarterRecipeMaps.MIXER,
                        List.of(material(site.material(), form.name(), form.count() - 1)), fluids,
                        StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
                }
                checked++;
            }
        }
        assertEquals(52, checked);
    }

    @Test
    void chiliChipsRetainBothSolidsAndDoNotBecomeAFluidRecipe() {
        var index = new UniversalRecipeIndex(FoodMaterialRuleCatalog.all());
        var chips = item("standalone_multi_item_food_9010");
        for (var form : forms("chili")) {
            var chili = material("chili", form.name(), form.count());
            var recipe = index.find(StarterRecipeMaps.MIXER, List.of(chili, chips), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertEquals("771", source(recipe).legacyLines());
            assertEquals(List.of(new RecipeIngredient(FoodMaterialItems.selector(chili), form.count()),
                new RecipeIngredient(FoodMaterialItems.selector(chips), 1)), recipe.itemInputs());
            assertEquals(List.of(item("standalone_multi_item_food_9020")), recipe.itemOutputs());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(16, recipe.durationTicks());
            assertTrue(recipe.fluidInputs().isEmpty());
            assertTrue(recipe.fluidOutputs().isEmpty());
            assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(chili), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
            assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(chips), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        }
    }

    @Test
    void oilVinegarFamiliesRetainEveryOrderedRegistrationIncludingRepeatedBarbecue() {
        var oils = family("cooking_oil");
        var vinegars = family("vinegar");
        assertEquals(List.of("binnie_juiceolive", "coconutmilk", "fish_oil", "hemp_oil", "hotfryingoil",
            "lin_oil", "nut_oil", "seed_oil", "sunflower_oil", "whale_oil"),
            oils.stream().map(id -> id.toString().substring("gt6modern:".length())).toList());
        assertEquals(List.of("applevinegar", "canevinegar", "ricevinegar", "vinegar"),
            vinegars.stream().map(id -> id.toString().substring("gt6modern:".length())).toList());
        var recipes = FoodMaterialRuleCatalog.all().stream()
            .filter(recipe -> Set.of("775", "776").contains(source(recipe).legacyLines())).toList();
        assertEquals(80, recipes.size());
        assertEquals(80, recipes.stream().map(UniversalProcessingRecipe::id).distinct().count());
        var salt = material("salt", "dust", 1);
        var pepper = material("pepper_black", "dust", 1);
        int cursor = 0;
        // Modern catalog order represents the source's unordered sets; oil outer, vinegar inner.
        for (var oil : oils) {
            for (var vinegar : vinegars) {
                var dressing = recipes.get(cursor++);
                assertEquals("775", source(dressing).legacyLines());
                assertEquals(List.of(new FluidVolume(oil, 100), new FluidVolume(vinegar, 100)), dressing.fluidInputs());
                assertEquals(List.of(fluid("potion_dressing", 250)), dressing.fluidOutputs());
                assertEquals(16, dressing.durationTicks());
                assertPayment(dressing, List.of(salt));
                var barbecue = recipes.get(cursor++);
                assertEquals("776", source(barbecue).legacyLines());
                assertEquals(List.of(fluid("ketchup", 250), new FluidVolume(vinegar, 125)), barbecue.fluidInputs());
                assertEquals(List.of(fluid("bbqsauce", 500)), barbecue.fluidOutputs());
                assertEquals(32, barbecue.durationTicks());
                assertPayment(barbecue, List.of(salt, pepper));
            }
        }
    }

    @Test
    void allEighteenSourceSitesHaveExactSidecarsAndNoLostOrAdditionalEvents() {
        var hashes = Map.ofEntries(
            Map.entry("747", "1e4e8f78dd0ef9cc"), Map.entry("750", "f2b6e09f083a23bb"),
            Map.entry("753", "0765487ca7204912"), Map.entry("756", "f13e3c29c96dc00c"),
            Map.entry("757", "d797947d6838d564"), Map.entry("758", "3d323e5f21b55d32"),
            Map.entry("759", "f715021a1951149d"), Map.entry("762", "884bdf583dc6e0dc"),
            Map.entry("763", "2ce7fade9f70e06c"), Map.entry("764", "d0025d8689311f9c"),
            Map.entry("765", "3d692c91f203dbbb"), Map.entry("766", "a677c465a821a986"),
            Map.entry("767", "ccbf77ebe6b43b2f"), Map.entry("768", "ce7a0a16a7a40670"),
            Map.entry("771", "843229f3d7011bab"), Map.entry("772", "080a7312023c28c1"),
            Map.entry("775", "cc46c6abab4e7f09"), Map.entry("776", "d5257f360abf18b9"));
        var recipes = FoodMaterialRuleCatalog.all().stream()
            .filter(recipe -> hashes.containsKey(source(recipe).legacyLines())).toList();
        assertEquals(135, recipes.size());
        assertEquals(hashes.keySet(), recipes.stream().map(recipe -> source(recipe).legacyLines()).collect(Collectors.toSet()));
        for (var recipe : recipes) {
            var evidence = source(recipe);
            var line = evidence.legacyLines();
            var method = Set.of("771", "776").contains(line) ? "addRecipe2" : "addRecipe1";
            assertEquals("recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-" + line
                + "-c23-" + method.toLowerCase(java.util.Locale.ROOT) + "-" + hashes.get(line), evidence.sourceEntryKey());
            assertEquals("legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java", evidence.legacyFile());
            assertEquals("RM.Mixer." + method, evidence.legacySymbol());
            assertEquals(FoodRecipeSource.PINNED_COMMIT, evidence.legacyCommit());
            assertEquals(StarterRecipeMaps.MIXER, recipe.recipeMapId());
            assertEquals(0, recipe.selector());
            assertEquals(0, recipe.specialValue());
        }
    }

    private static void assertPayment(UniversalProcessingRecipe recipe, List<RecipeItemStack> items) {
        assertEquals(items.stream().map(item -> new RecipeIngredient(FoodMaterialItems.selector(item), item.itemCount())).toList(),
            recipe.itemInputs());
        assertEquals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), recipe.energy());
        assertTrue(recipe.itemOutputs().isEmpty());
        var index = new UniversalRecipeIndex(List.of(recipe));
        assertTrue(index.find(StarterRecipeMaps.MIXER, items, recipe.fluidInputs(), StarterEnergyTypes.ELECTRICITY, 16).isPresent());
        for (int slot = 0; slot < items.size(); slot++) {
            var missing = new ArrayList<>(items);
            missing.remove(slot);
            assertTrue(index.find(StarterRecipeMaps.MIXER, missing, recipe.fluidInputs(), StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        }
        for (int slot = 0; slot < recipe.fluidInputs().size(); slot++) {
            var shortFluids = new ArrayList<>(recipe.fluidInputs());
            var fluid = shortFluids.get(slot);
            shortFluids.set(slot, new FluidVolume(fluid.fluidId(), fluid.amountMb() - 1));
            assertTrue(index.find(StarterRecipeMaps.MIXER, items, shortFluids, StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        }
    }

    private static FoodRecipeSource source(UniversalProcessingRecipe recipe) {
        return FoodMaterialRuleCatalog.sources().get(recipe.id());
    }

    private static List<Form> forms(String material) {
        var forms = new ArrayList<Form>();
        if (material.equals("sugar")) forms.add(new Form("gem_chipped", 4));
        forms.addAll(List.of(new Form("dust", 1), new Form("dust_small", 4), new Form("dust_tiny", 9)));
        return forms;
    }

    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }

    private static RecipeItemStack item(String path) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + path), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static FluidVolume fluid(String path, long amount) {
        return new FluidVolume(FluidId.gt6Modern(path), amount);
    }

    private static List<FluidId> family(String path) {
        return CompleteFluidCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.definition().tags().contains(FluidTag.gt6Modern("legacy/" + path)))
            .map(entry -> entry.id()).toList();
    }

    private record Form(String name, long count) {}
    private record DrinkSite(int line, String material, String input, long amount, String output, long ticks) {}
}
