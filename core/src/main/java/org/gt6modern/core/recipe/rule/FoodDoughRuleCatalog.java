// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Food139-152 item-listener dough processing; native furnace edits are F04-owned. */
final class FoodDoughRuleCatalog {
    private record Row(int line, String hash, String name, RecipeMapId map, int inputCount,
            RecipeIngredient extra, int output, int outputCount, int ticks, EnergyRequirement energy) {}
    private static final EnergyRequirement RU = new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16);
    private static final EnergyRequirement KU = new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16);
    private static final EnergyRequirement EU = new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16);
    private static final List<Row> ROWS = List.of(
        new Row(139, "6885ee1b947eb1b7", "foodDough", StarterRecipeMaps.ROLLING_MILL, 1, null, 4000, 1, 16, RU),
        new Row(140, "49446bdb1ce2868f", "foodDough", StarterRecipeMaps.MIXER, 1, material("sugar", "gem_chipped", 4), 32001, 2, 16, EU),
        new Row(141, "f1e87f35e74626a6", "foodDough", StarterRecipeMaps.MIXER, 1, material("sugar", "dust", 1), 32001, 2, 16, EU),
        new Row(142, "38732385314ca504", "foodDough", StarterRecipeMaps.MIXER, 1, material("cocoa", "dust", 1), 32002, 1, 16, EU),
        new Row(143, "7ec6be679c79d3de", "foodDough", StarterRecipeMaps.MIXER, 1, material("chocolate", "dust", 1), 32002, 2, 16, EU),
        new Row(146, "2000eeaf53c9cbf1", "foodDough", StarterRecipeMaps.PRESS, 1, mold(10801), 5000, 1, 16, KU),
        new Row(147, "d86c2bbbc8983d06", "foodDough", StarterRecipeMaps.PRESS, 2, mold(10802), 6000, 1, 32, KU),
        new Row(148, "9150b49a894c76e7", "foodDough", StarterRecipeMaps.PRESS, 3, mold(10803), 7000, 1, 48, KU),
        new Row(149, "dfd8b0d4710eb9d3", "foodDough", StarterRecipeMaps.PRESS, 4, mold(10805), 14000, 1, 64, KU),
        new Row(152, "34dea15779d8073c", "foodSugarDough", StarterRecipeMaps.PRESS, 4, mold(10804), 3000, 1, 64, KU));

    private FoodDoughRuleCatalog() {}

    static void append(List<RecipeItemStack> registrations, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        var registry = new OreDictionaryRuleRegistry();
        int ordinal = 0;
        for (var stack : registrations) {
            for (String name : List.of("foodDough", "foodSugarDough")) {
                if (stack.tags().contains(FoodCropRuleCatalog.tag(name))) {
                    registry.register(String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name, name, stack);
                }
            }
        }
        for (var row : ROWS) {
            registry.listen("f05_dough_l" + row.line(), List.of(row.name()), event -> {
                var input = event.stack();
                var ingredients = new java.util.ArrayList<RecipeIngredient>();
                ingredients.add(new RecipeIngredient(FoodMaterialItems.selector(input), row.inputCount()));
                if (row.extra() != null) ingredients.add(row.extra());
                String identity = input.itemId().toString().replace(':', '_')
                    + (input.components().isEmpty() ? "" : "_" + java.util.HexFormat.of().formatHex(
                        new java.util.TreeMap<>(input.components()).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                var id = RecipeId.gt6Modern(row.map().toString().replace("gt6modern:", "") + "/f05_food_l" + row.line() + "_" + identity);
                var recipe = new UniversalProcessingRecipe(id, row.map(), List.copyOf(ingredients),
                    List.of(new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + row.output()),
                        row.outputCount(), Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty())),
                    List.of(10000), List.of(), List.of(), row.ticks(), row.energy(), 0, new RecipeFlags(false, true, true));
                var previous = recipes.putIfAbsent(id, recipe);
                if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting dough recipe " + id);
                String symbol = row.map().equals(StarterRecipeMaps.ROLLING_MILL) ? "RM.RollingMill.addRecipe1"
                    : row.map().equals(StarterRecipeMaps.MIXER) ? "RM.Mixer.addRecipe2" : "RM.Press.addRecipe2";
                sources.put(id, new FoodRecipeSource("recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-"
                    + row.line() + "-c24-addrecipe" + (row.extra() == null ? 1 : 2) + "-" + row.hash(),
                    "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java",
                    Integer.toString(row.line()), symbol, FoodRecipeSource.PINNED_COMMIT));
            });
        }
    }

    private static RecipeIngredient mold(int metadata) {
        return new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse(
            "gt6modern:standalone_multi_item_technological_" + metadata), Map.of()), 0);
    }

    private static RecipeIngredient material(String path, String form, int count) {
        var id = MaterialId.gt6Modern(path);
        var stack = form.equals("dust")
            ? RecipeMaterialOutputs.dust(id, new MaterialAmount(MaterialAmount.UNITS_PER_WHOLE), FoodMaterialItems::resolve).orElseThrow()
            : FoodMaterialItems.resolve(id, form, count).orElseThrow();
        return new RecipeIngredient(FoodMaterialItems.selector(stack), stack.itemCount());
    }
}
