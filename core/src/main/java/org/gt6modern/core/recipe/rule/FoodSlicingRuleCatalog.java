// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;

/** The sixteen Food/Crops slicer source calls, with physical nonconsuming molds. */
final class FoodSlicingRuleCatalog {
    private record Row(String loader, int line, String hash, List<String> names,
            List<String> excluded, int mold, int output, int count) {}
    private static final List<Row> ROWS = List.of(
        row("Food", 130, "af701bc729161d7d", "foodCheese", "", 10901, 1001, 4),
        row("Food", 297, "1a3f311554e806f4", "foodBoiledegg", "listAllmeatsubstitute", 10901, 1072, 4),
        row("Crops", 477, "ad2e21ff8d8a6e9b", "cropAppleGreen", "", 10907, 211, 4),
        row("Crops", 481, "c723b5035d9f184b", "cropAppleYellow", "", 10907, 221, 4),
        row("Crops", 485, "cdecf933c03f2677", "cropAppleDarkRed", "", 10907, 241, 4),
        row("Crops", 489, "7fcb75bed63cc310", "cropAppleRed", "", 10907, 231, 4),
        row("Crops", 637, "0d563619dc23a03c", "cropLemon", "cropCitron|cropBuddhaHand", 10901, 1, 4),
        row("Crops", 779, "924d011b9f981562", "cropBanana|cropRedBanana", "", 10901, 91, 4),
        row("Crops", 788, "0962a82216418ff2", "cropAnanas|cropPineapple", "", 10901, 271, 4),
        row("Crops", 797, "1f735c2b2dffac24", "cropCarrot|cropWildcarrots", "", 10901, 81, 4),
        row("Crops", 807, "ad04353b9500401a", "cropPotato", "", 10901, 9000, 1),
        row("Crops", 808, "fa7765f1479060fa", "cropPotato", "", 10902, 8000, 1),
        row("Crops", 817, "019e5ace9b68b147", "cropTomato", "", 10901, 11, 4),
        row("Crops", 825, "c0e925f08794a8a2", "cropCucumber", "", 10901, 41, 4),
        row("Crops", 831, "8e8a94926290eefa", "cropPickle|foodPickles", "", 10901, 43, 4),
        row("Crops", 837, "bb5684320ca0fadf", "cropOnion", "", 10901, 31, 4));

    private FoodSlicingRuleCatalog() {}

    static void append(String loader, List<RecipeItemStack> registrations,
            Map<RecipeId, UniversalProcessingRecipe> recipes, Map<RecipeId, FoodRecipeSource> sources) {
        var rows = ROWS.stream().filter(row -> row.loader().equals(loader)).toList();
        var names = new java.util.LinkedHashSet<String>();
        rows.forEach(row -> names.addAll(row.names()));
        var registry = new OreDictionaryRuleRegistry();
        int ordinal = 0;
        for (var stack : registrations) {
            for (String name : names) {
                if (stack.tags().contains(FoodCropRuleCatalog.tag(name))) {
                    registry.register(String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name, name, stack);
                }
            }
        }
        for (var row : rows) {
            registry.listen("f05_slicing_" + loader + "_" + row.line(), row.names(), event -> {
                var input = event.stack();
                if (row.excluded().stream().map(FoodCropRuleCatalog::tag).anyMatch(input.tags()::contains)) return;
                String identity = input.itemId().toString().replace(':', '_')
                    + (input.components().isEmpty() ? "" : "_" + java.util.HexFormat.of().formatHex(
                        new java.util.TreeMap<>(input.components()).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                var id = RecipeId.gt6Modern("slicer/f05_" + loader.toLowerCase(java.util.Locale.ROOT) + "_l"
                    + row.line() + "_" + FoodCropRuleCatalog.tag(event.name()).path().replace('/', '_') + "_" + identity);
                var recipe = new UniversalProcessingRecipe(id, StarterRecipeMaps.SLICER,
                    List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), 1),
                        new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse(
                            "gt6modern:standalone_multi_item_technological_" + row.mold()), Map.of()), 0)),
                    List.of(new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + row.output()),
                        row.count(), Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty())),
                    List.of(10000), List.of(), List.of(), 16,
                    new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, new RecipeFlags(false, true, true));
                var previous = recipes.putIfAbsent(id, recipe);
                if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting slicing recipe " + id);
                sources.put(id, new FoodRecipeSource("recipes/src-main-java-gregtech-loaders-c-loader_recipes_"
                    + loader.toLowerCase(java.util.Locale.ROOT) + ".java-" + row.line() + "-c"
                    + (loader.equals("Food") ? 24 : 13) + "-addrecipe2-" + row.hash(),
                    "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_" + loader + ".java",
                    Integer.toString(row.line()), "RM.Slicer.addRecipe2", FoodRecipeSource.PINNED_COMMIT));
            });
        }
    }

    private static Row row(String loader, int line, String hash, String names, String excluded,
            int mold, int output, int count) {
        return new Row(loader, line, hash, List.of(names.split("\\|")),
            excluded.isEmpty() ? List.of() : List.of(excluded.split("\\|")), mold, output, count);
    }
}
