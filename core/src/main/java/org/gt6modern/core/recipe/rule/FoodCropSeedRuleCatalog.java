// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Crops L258-304 seed Squeezer/Juicer listeners. */
final class FoodCropSeedRuleCatalog {
    private record Row(List<String> names, int squeezerLine, String squeezerHash,
            int juicerLine, String juicerHash, String fluid, long squeezed, long juiced,
            RecipeItemStack remains, int squeezeChance, int juiceChance) {}
    private static final List<Row> ROWS = List.of(
        row("seedSoybean|seedCoffee|seedCrop|seedThistle|seedFlower|seedWitherShrub|seedHellderberry|seedGhost|seedQuartzBerry|seedHellBush",
            258, "98a48f583c62e2e0", 259, "6411e4b2d7811b14", "seed_oil", 20, 20),
        row("seedMelon|seedStrawberry|seedTurnip|seedBeet|seedCorn|seedsAcresia|seedMisc",
            263, "ab12d3f5bf245110", 264, "c419bd391d6b8471", "seed_oil", 30, 30),
        row("seedRice|seedApple|seedGrape|seedTea|seedCabbage|seedPurplePear",
            268, "b486af991a574813", 269, "cdb4c00d893cd365", "seed_oil", 40, 40),
        row("seedWheat|seedBarley|seedOats|seedAbyssalOats|seedRye|seedCamellia",
            273, "1408107bbe2bb4b9", 274, "a823cc2da4a4f175", "seed_oil", 50, 50),
        row("seedPumpkin|seedDarkFruit|seedAspectrus",
            278, "f9870e92cacbc91d", 279, "71536ad69f0a1efb", "seed_oil", 60, 60),
        row("seedCotton|seedHemp", 283, "a4ed92619926e97b", 284, "5971003039c55420",
            "lubricant", 5, 5),
        row("seedFlax", 288, "e589b26c8d868cae", 289, "c219f716c0b91172",
            "lubricant", 10, 10),
        new Row(List.of("seedCanola"), 297, "1c938bae7cf6c1ad", 298, "33e323187b792f83",
            "lubricant", 7, 6, item(12100, 1), 3000, 4000),
        row("seedSunflower", 303, "f6bfb0a194677eec", 304, "a258445057adeeab",
            "sunflower_oil", 100, 75));

    private FoodCropSeedRuleCatalog() {}

    static void append(List<RecipeItemStack> registrations, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        var registry = new OreDictionaryRuleRegistry();
        int ordinal = 0;
        for (var stack : registrations) for (var row : ROWS) for (String name : row.names()) {
            if (stack.tags().contains(FoodCropRuleCatalog.tag(name))) registry.register(
                String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name, name, stack);
        }
        for (var row : ROWS) registry.listen("f05_crop_seed_l" + row.squeezerLine(), row.names(), event -> {
            var input = event.stack();
            if (input.itemId().equals(NamespacedId.parse("gt6modern:form_dust"))
                    || input.tags().contains(NamespacedId.parse("gt6modern:forms/dust"))
                    || input.materialForm().map(form -> form.form().id().toString().equals("gt6modern:dust"))
                        .orElse(false)) return;
            add(recipes, sources, input, event.name(), row, false);
            add(recipes, sources, input, event.name(), row, true);
        });
    }

    private static void add(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String name, Row row, boolean juicer) {
        int line = juicer ? row.juicerLine() : row.squeezerLine();
        var map = juicer ? StarterRecipeMaps.JUICER : StarterRecipeMaps.SQUEEZER;
        var output = row.remains() == null ? List.<RecipeItemStack>of() : List.of(row.remains());
        var chances = row.remains() == null ? List.<Integer>of()
            : List.of(juicer ? row.juiceChance() : row.squeezeChance());
        String identity = input.itemId().toString().replace(':', '_') + (input.components().isEmpty() ? "" : "_"
            + java.util.HexFormat.of().formatHex(new java.util.TreeMap<>(input.components()).toString()
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        RecipeId id = RecipeId.gt6Modern(map.value().path() + "/f05_crop_l" + line + "_"
            + FoodCropRuleCatalog.tag(name).path().replace('/', '_') + "_" + identity);
        var recipe = new UniversalProcessingRecipe(id, map,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), 1)),
            output, chances, List.of(),
            List.of(new FluidVolume(FluidId.gt6Modern(row.fluid()), juicer ? row.juiced() : row.squeezed())),
            16, new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            new RecipeFlags(false, true, true));
        var previous = recipes.putIfAbsent(id, recipe);
        if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting seed recipe " + id);
        String hash = juicer ? row.juicerHash() : row.squeezerHash();
        int column = line == 297 || line == 298 ? 20 : 16;
        String owner = juicer ? "Juicer" : "Squeezer";
        sources.put(id, new FoodRecipeSource(
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-" + line
                + "-c" + column + "-addrecipe1-" + hash,
            "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java",
            Integer.toString(line), "RM." + owner + ".addRecipe1", FoodRecipeSource.PINNED_COMMIT));
    }

    private static Row row(String names, int squeezeLine, String squeezeHash, int juiceLine, String juiceHash,
            String fluid, long squeezed, long juiced) {
        return new Row(List.of(names.split("\\|")), squeezeLine, squeezeHash, juiceLine, juiceHash,
            fluid, squeezed, juiced, null, 0, 0);
    }

    private static RecipeItemStack item(int metadata, long count) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + metadata),
            count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
