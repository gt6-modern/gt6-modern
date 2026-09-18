// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;

/** Eight clean-install crop mortarize calls; external machine APIs are not GT recipes. */
final class FoodCropMillingRuleCatalog {
    private record Row(int line, List<String> names, String material, int grass, boolean dustGuard) {}
    private static final List<Row> ROWS = List.of(
        new Row(161, List.of("cropRice", "cropWildRice"), "rice", 12000, true),
        new Row(177, List.of("cropOats"), "oat", 12000, true),
        new Row(194, List.of("cropAbyssalOats"), "abyssal_oat", 12001, true),
        new Row(211, List.of("cropBarley"), "barley", 12000, true),
        new Row(227, List.of("cropRye"), "rye", 12000, true),
        new Row(243, List.of("cropWheat"), "wheat", 12000, true),
        new Row(457, List.of("cropCorn"), "corn", 0, false),
        new Row(464, List.of("cropDevilishMaize"), "corn", 0, false));

    private FoodCropMillingRuleCatalog() {}

    static void append(List<RecipeItemStack> registrations, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        var registry = new OreDictionaryRuleRegistry();
        var names = new java.util.LinkedHashSet<String>();
        ROWS.forEach(row -> names.addAll(row.names()));
        int ordinal = 0;
        for (var stack : registrations) for (String name : names) {
            if (stack.tags().contains(FoodCropRuleCatalog.tag(name))) {
                registry.register(String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name, name, stack);
            }
        }
        for (var row : ROWS) registry.listen("f05_milling_l" + row.line(), row.names(), event -> {
            var input = event.stack();
            if (row.dustGuard() && (input.tags().contains(NamespacedId.parse("gt6modern:forms/dust"))
                    || input.itemId().equals(NamespacedId.parse("gt6modern:form_dust"))
                    || input.materialForm().map(variant -> variant.form().id().toString()
                        .equals("gt6modern:dust")).orElse(false))) return;
            var outputs = new java.util.ArrayList<RecipeItemStack>();
            outputs.add(RecipeMaterialOutputs.dust(MaterialId.gt6Modern(row.material()),
                new MaterialAmount(MaterialAmount.UNITS_PER_WHOLE), FoodMaterialItems::resolve).orElseThrow());
            if (row.grass() != 0) outputs.add(new RecipeItemStack(NamespacedId.parse(
                "gt6modern:standalone_multi_item_food_" + row.grass()), 1, Set.of(), Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty()));
            String identity = input.itemId().toString().replace(':', '_')
                + (input.components().isEmpty() ? "" : "_" + java.util.HexFormat.of().formatHex(
                    new java.util.TreeMap<>(input.components()).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            for (boolean shredder : List.of(false, true)) {
                String map = shredder ? "shredder" : "mortar";
                var id = RecipeId.gt6Modern(map + "/f05_crop_l" + row.line() + "_"
                    + FoodCropRuleCatalog.tag(event.name()).path().replace('/', '_') + "_" + identity);
                var recipe = new UniversalProcessingRecipe(id, shredder ? StarterRecipeMaps.SHREDDER : StarterRecipeMaps.MORTAR,
                    List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), 1)),
                    List.copyOf(outputs), outputs.stream().map(output -> 10000).toList(), List.of(), List.of(), 64,
                    new EnergyRequirement(shredder ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH, 16),
                    0, new RecipeFlags(false, true, true));
                var previous = recipes.putIfAbsent(id, recipe);
                if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting milling recipe " + id);
                sources.put(id, new FoodRecipeSource("source/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java#L"
                    + row.line() + "#RM.mortarize@" + FoodRecipeSource.PINNED_COMMIT,
                    "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java",
                    Integer.toString(row.line()), "RM.mortarize", FoodRecipeSource.PINNED_COMMIT));
            }
        });
    }
}
