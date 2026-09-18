// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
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

/** Crops L166-249 direct grain-bale Shredder and Drying pairs. */
final class FoodCropBaleDirectRuleCatalog {
    private record Row(String name, String material, int grass, int shredLine, String shredHash,
            int dryLine, String dryHash, int dryTicks, int distilled) {}
    private static final List<Row> ROWS = List.of(
        new Row("baleRice", "rice", 12000, 166, "b0c6b11d86a9414e", 167, "462f382641f2b508", 360, 180),
        new Row("baleOats", "oat", 12000, 182, "7d33867da0b31f50", 183, "7565dc7bffa90304", 360, 180),
        new Row("baleAbyssalOats", "abyssal_oat", 12001, 200, "447034879fb864b5", 201, "852a5da47299b13a", 90, 45),
        new Row("baleBarley", "barley", 12000, 216, "f5fbd3718e03dd83", 217, "1e04cdd17a7e19e9", 360, 180),
        new Row("baleRye", "rye", 12000, 232, "bf82b3b4a2fa7636", 233, "3452673dd66a8dd0", 360, 180),
        new Row("baleWheat", "wheat", 12000, 248, "bf96b1c3e00ccd00", 249, "baa30604ddb8347a", 360, 180));

    private FoodCropBaleDirectRuleCatalog() {}

    static void append(List<RecipeItemStack> registrations, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        var registry = new OreDictionaryRuleRegistry();
        int ordinal = 0;
        for (var stack : registrations) for (var row : ROWS) {
            if (stack.tags().contains(FoodCropRuleCatalog.tag(row.name()))) registry.register(
                String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + row.name(), row.name(), stack);
        }
        for (var row : ROWS) registry.listen("f05_crop_bale_l" + row.shredLine(), List.of(row.name()), event -> {
            var input = event.stack();
            String suffix = FoodCropRuleCatalog.tag(event.name()).path().replace('/', '_') + "_"
                + input.itemId().toString().replace(':', '_') + (input.components().isEmpty() ? "" : "_"
                + java.util.HexFormat.of().formatHex(new java.util.TreeMap<>(input.components()).toString()
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            var ingredient = new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), 1);
            RecipeId shredId = RecipeId.gt6Modern("shredder/f05_crop_l" + row.shredLine() + "_" + suffix);
            var dust = FoodMaterialItems.resolve(MaterialId.gt6Modern(row.material()), "dust", 9).orElseThrow();
            recipes.put(shredId, new UniversalProcessingRecipe(shredId, StarterRecipeMaps.SHREDDER,
                List.of(ingredient), List.of(dust, item(row.grass(), 9)), List.of(10000, 10000),
                List.of(), List.of(), 144, new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16), 0,
                new RecipeFlags(false, true, true)));
            sources.put(shredId, source(row.shredLine(), 15, row.shredHash(), "Shredder"));

            RecipeId dryId = RecipeId.gt6Modern("drying/f05_crop_l" + row.dryLine() + "_" + suffix);
            recipes.put(dryId, new UniversalProcessingRecipe(dryId, StarterRecipeMaps.DRYING,
                List.of(ingredient), List.of(baleDry()), List.of(10000), List.of(),
                List.of(new FluidVolume(FluidId.gt6Modern("distilled_water"), row.distilled())),
                row.dryTicks(), new EnergyRequirement(StarterEnergyTypes.HEAT, 16), 0,
                new RecipeFlags(false, true, true)));
            sources.put(dryId, source(row.dryLine(), 13, row.dryHash(), "Drying"));
        });
    }

    private static FoodRecipeSource source(int line, int column, String hash, String owner) {
        return new FoodRecipeSource(
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-" + line
                + "-c" + column + "-addrecipe1-" + hash,
            "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java",
            Integer.toString(line), "RM." + owner + ".addRecipe1", FoodRecipeSource.PINNED_COMMIT);
    }

    private static RecipeItemStack item(int metadata, long count) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + metadata),
            count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
    private static RecipeItemStack baleDry() {
        var components = Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"1\"}");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:bale_grass"), 1, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
