// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;

/** All twenty Crops compact/unpack calls, using the source clean-install fallbacks. */
final class FoodCropPackingRuleCatalog {
    private record Row(int line, List<String> names, boolean packing, boolean dustGuard, RecipeItemStack output) {}
    private static final List<Row> ROWS = List.of(
        unpack(89, "baleGrassRotten", food(12003, 9)),
        unpack(100, "baleGrassMoldy", food(12002, 9)),
        unpack(111, "baleGrassDry", food(12001, 9)),
        unpack(123, "baleGrass", food(12000, 9)),
        pack(127, "itemGrassRotten", false, bale("bale_grass", 3)),
        pack(131, "itemGrassMoldy", false, bale("bale_grass", 2)),
        pack(135, "itemGrassDry|cropStraw", false, bale("bale_grass", 1)),
        pack(140, "itemGrass", false, bale("bale_grass", 0)),
        pack(163, "cropRice|cropWildRice", true, bale("bale_crop", 3)),
        unpack(169, "baleRice", food(12007, 9)),
        pack(179, "cropOats", true, bale("bale_crop", 1)),
        unpack(185, "baleOats", food(12005, 9)),
        // The Netherlicious crop/bale is optional, absent from the clean-install registry.
        pack(196, "cropAbyssalOats", true, bale("bale_grass", 1)),
        unpack(203, "baleAbyssalOats", food(12001, 9)),
        pack(213, "cropBarley", true, bale("bale_crop", 2)),
        unpack(219, "baleBarley", food(12006, 9)),
        pack(229, "cropRye", true, bale("bale_crop", 0)),
        unpack(235, "baleRye", food(12004, 9)),
        pack(245, "cropWheat", true, item("minecraft:hay_block", 1)),
        unpack(251, "baleWheat", item("minecraft:wheat", 9)));

    private FoodCropPackingRuleCatalog() {}

    static void append(List<RecipeItemStack> registrations, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        var registry = new OreDictionaryRuleRegistry();
        var names = new java.util.LinkedHashSet<String>();
        ROWS.forEach(row -> names.addAll(row.names()));
        int ordinal = 0;
        for (var input : registrations) for (String name : names) {
            if (input.tags().contains(FoodCropRuleCatalog.tag(name))) registry.register(
                String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name, name, input);
        }
        for (var row : ROWS) registry.listen("f05_crop_packing_l" + row.line(), row.names(), event -> {
            var input = event.stack();
            if (row.dustGuard() && (input.itemId().equals(NamespacedId.parse("gt6modern:form_dust"))
                    || input.tags().contains(NamespacedId.parse("gt6modern:forms/dust"))
                    || input.materialForm().map(form -> form.form().id().toString().equals("gt6modern:dust")).orElse(false))) return;
            String identity = input.itemId().toString().replace(':', '_') + (input.components().isEmpty() ? "" : "_"
                + java.util.HexFormat.of().formatHex(new java.util.TreeMap<>(input.components()).toString()
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            var maps = row.packing() ? List.of(StarterRecipeMaps.BOXINATOR, StarterRecipeMaps.COMPRESSOR)
                : List.of(StarterRecipeMaps.UNBOXINATOR);
            for (var map : maps) {
                var id = RecipeId.gt6Modern(map.toString().replace("gt6modern:", "") + "/f05_crop_l" + row.line()
                    + "_" + FoodCropRuleCatalog.tag(event.name()).path().replace('/', '_') + "_" + identity);
                var recipe = new UniversalProcessingRecipe(id, map,
                    List.of(new RecipeIngredient(FoodMaterialItems.selector(input), row.packing() ? 9 : input.itemCount())),
                    List.of(row.output()), List.of(10000), List.of(), List.of(), 16,
                    new EnergyRequirement(map.equals(StarterRecipeMaps.COMPRESSOR)
                        ? StarterEnergyTypes.KINETIC_PUSH : StarterEnergyTypes.ELECTRICITY, 16),
                    0, new RecipeFlags(false, true, true), map.equals(StarterRecipeMaps.BOXINATOR) ? 9 : 0);
                var previous = recipes.putIfAbsent(id, recipe);
                if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting packing recipe " + id);
                String symbol = row.packing() ? "RM.compact" : "RM.unpack";
                String path = "src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java";
                sources.put(id, new FoodRecipeSource("source/" + path + "#L" + row.line() + "#" + symbol + "@"
                    + FoodRecipeSource.PINNED_COMMIT, "legacy-reference/" + path, Integer.toString(row.line()), symbol,
                    FoodRecipeSource.PINNED_COMMIT));
            }
        });
    }

    private static Row pack(int line, String names, boolean dustGuard, RecipeItemStack output) {
        return new Row(line, List.of(names.split("\\|")), true, dustGuard, output);
    }
    private static Row unpack(int line, String name, RecipeItemStack output) {
        return new Row(line, List.of(name), false, false, output);
    }
    private static RecipeItemStack food(int metadata, int count) {
        return item("gt6modern:standalone_multi_item_food_" + metadata, count);
    }
    private static RecipeItemStack item(String id, int count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
    private static RecipeItemStack bale(String path, int variant) {
        var components = Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"" + variant + "\"}");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + path), 1, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
