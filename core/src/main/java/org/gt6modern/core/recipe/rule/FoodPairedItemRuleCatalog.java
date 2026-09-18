// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;

/** The three source TwoNames item recipes; both registered names are required. */
final class FoodPairedItemRuleCatalog {
    private record Row(String loader, int line, String first, String second, int output) {}
    private static final List<Row> ROWS = List.of(
        new Row("Crops", 49, "flowerCerublossom", "flowerDesertNova", 0),
        new Row("Food", 255, "foodSugarDough", "foodRaisins", 32004),
        new Row("Food", 259, "foodSugarDough", "foodChocolateraisins", 32005));
    private FoodPairedItemRuleCatalog() {}

    static void append(String loader, List<RecipeItemStack> registrations,
            Map<RecipeId, UniversalProcessingRecipe> recipes, Map<RecipeId, FoodRecipeSource> sources) {
        var rows = ROWS.stream().filter(row -> row.loader().equals(loader)).toList();
        var names = new java.util.LinkedHashSet<String>();
        rows.forEach(row -> { names.add(row.first()); names.add(row.second()); });
        var registry = new OreDictionaryRuleRegistry();
        int ordinal = 0;
        for (var stack : registrations) for (String name : names) {
            if (stack.tags().contains(FoodCropRuleCatalog.tag(name))) registry.register(
                String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name, name, stack);
        }
        for (var row : rows) {
            int[] occurrence = {0};
            registry.listenTwo("f05_paired_" + loader + "_l" + row.line(), row.first(), row.second(), (first, second) -> {
                if (row.output() != 0 && (first.itemId().equals(NamespacedId.parse("gt6modern:standalone_multi_item_food_32004"))
                    || first.itemId().equals(NamespacedId.parse("gt6modern:standalone_multi_item_food_32005")))) return;
                var ingredients = new java.util.ArrayList<RecipeIngredient>();
                ingredients.add(new RecipeIngredient(FoodMaterialItems.selector(first), first.itemCount()));
                ingredients.add(new RecipeIngredient(FoodMaterialItems.selector(second), second.itemCount()));
                RecipeItemStack output;
                if (row.output() == 0) {
                    for (String material : List.of("arcane_ashes", "vinteum")) {
                        var dust = FoodMaterialItems.resolve(MaterialId.gt6Modern(material), "dust", 1).orElseThrow();
                        ingredients.add(new RecipeIngredient(FoodMaterialItems.selector(dust), 1));
                    }
                    output = FoodMaterialItems.resolve(MaterialId.gt6Modern("vinteum_purified"), "dust", 1).orElseThrow();
                } else {
                    output = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + row.output()),
                        1, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
                }
                // Both source-name replay deliveries remain represented, including identical pairs.
                var id = RecipeId.gt6Modern("mixer/f05_paired_" + loader.toLowerCase(java.util.Locale.ROOT)
                    + "_l" + row.line() + "_event_" + occurrence[0]++);
                recipes.put(id, new UniversalProcessingRecipe(id, StarterRecipeMaps.MIXER, List.copyOf(ingredients),
                    List.of(output), List.of(10000), List.of(), List.of(), 16,
                    new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, new RecipeFlags(false, true, true)));
                String symbol = row.line() == 49 ? "RM.Mixer.addRecipeX" : "RM.Mixer.addRecipe2";
                String path = "src/main/java/gregtech/loaders/c/Loader_Recipes_" + loader + ".java";
                String key = row.line() == 49
                    ? "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-49-c16-addrecipex-a7927b48fcdc6c55"
                    : sourceKey(row.line());
                sources.put(id, new FoodRecipeSource(key, "legacy-reference/" + path,
                    Integer.toString(row.line()), symbol, FoodRecipeSource.PINNED_COMMIT));
            });
        }
    }

    private static String sourceKey(int line) {
        return "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-" + line
            + "-c24-addrecipe2-" + (line == 255 ? "4c5317ab578a0700" : "dc415a647428623c");
    }
}
