// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;

/** Food125/126/132/133: vanilla and cheese, with the full DUST_BASED prefix guard. */
final class FoodIngredientMillingRuleCatalog {
    private record Row(String name, String material, int shredderLine, String shredderKey, String mortarKey) {}
    private static final List<Row> ROWS = List.of(
        new Row("foodVanilla", "vanilla", 125, "87e51d2696a7ee80", "af791d6a07f9dd5f"),
        new Row("foodCheese", "cheese", 132, "fd67b85a75c4ed6a", "50ff2e2c025edbd7"));
    private static final Set<String> DUST_FORMS = CompleteContentCatalog.loadDefault().forms().stream()
        .filter(form -> form.legacyTags().contains("DUST_BASED"))
        .map(form -> form.path()).collect(java.util.stream.Collectors.toUnmodifiableSet());
    private static final Set<NamespacedId> NATIVE_DUSTS = java.util.stream.Stream.of(
        "sugar", "redstone", "gunpowder", "glowstone_dust", "blaze_powder")
        .map(path -> NamespacedId.parse("minecraft:" + path)).collect(java.util.stream.Collectors.toUnmodifiableSet());
    private FoodIngredientMillingRuleCatalog() {}

    static void append(List<RecipeItemStack> registrations, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        var registry = new OreDictionaryRuleRegistry();
        int ordinal = 0;
        for (var stack : registrations) for (var row : ROWS) {
            if (stack.tags().contains(FoodCropRuleCatalog.tag(row.name()))) registry.register(
                String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + row.name(), row.name(), stack);
        }
        for (var row : ROWS) registry.listen("f05_ingredient_milling_" + row.material(), List.of(row.name()), event -> {
            var input = event.stack();
            if (dustBased(input)) return;
            String identity = input.itemId().toString().replace(':', '_') + (input.components().isEmpty() ? "" : "_"
                + java.util.HexFormat.of().formatHex(new java.util.TreeMap<>(input.components()).toString()
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            for (boolean shredder : List.of(true, false)) {
                int line = row.shredderLine() + (shredder ? 0 : 1);
                var map = shredder ? StarterRecipeMaps.SHREDDER : StarterRecipeMaps.MORTAR;
                var output = RecipeMaterialOutputs.dust(MaterialId.gt6Modern(row.material()),
                    MaterialAmount.ofWholeFraction(1, shredder ? 1 : 2), FoodMaterialItems::resolve);
                if (output.isEmpty()) continue;
                var id = RecipeId.gt6Modern((shredder ? "shredder" : "mortar") + "/f05_food_l" + line + "_" + identity);
                recipes.put(id, new UniversalProcessingRecipe(id, map,
                    List.of(new RecipeIngredient(FoodMaterialItems.selector(input), input.itemCount())),
                    List.of(output.orElseThrow()), List.of(10000), List.of(), List.of(), 16,
                    new EnergyRequirement(shredder ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH, 16),
                    0, new RecipeFlags(false, true, true)));
                sources.put(id, new FoodRecipeSource("recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-"
                    + line + "-c24-addrecipe1-" + (shredder ? row.shredderKey() : row.mortarKey()),
                    "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java", Integer.toString(line),
                    shredder ? "RM.Shredder.addRecipe1" : "RM.Mortar.addRecipe1", FoodRecipeSource.PINNED_COMMIT));
            }
        });
    }

    private static boolean dustBased(RecipeItemStack input) {
        if (NATIVE_DUSTS.contains(input.itemId())) return true;
        String path = input.itemId().path();
        if (input.itemId().namespace().equals("gt6modern") && MaterialFormKeys.isFormPath(path)
                && DUST_FORMS.contains(MaterialFormKeys.formPathOf(path))) return true;
        if (input.materialForm().map(form -> DUST_FORMS.contains(form.form().id().value().path())).orElse(false)) return true;
        return DUST_FORMS.stream().anyMatch(form -> input.tags().contains(NamespacedId.parse("gt6modern:forms/" + form)));
    }
}
