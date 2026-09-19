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
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Direct Crops flower-listener machine routes beyond the paired-flower rule. */
final class FoodFlowerRuleCatalog {
    private FoodFlowerRuleCatalog() {}

    static void append(List<RecipeItemStack> registrations, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        var registry = new OreDictionaryRuleRegistry();
        int ordinal = 0;
        var listenedNames = List.of("flowerCerublossom", "flowerCinderpearl", "flowerShimmerleaf");
        for (var stack : registrations) {
            for (String name : listenedNames) {
                if (stack.tags().contains(FoodCropRuleCatalog.tag(name))) {
                    registry.register(String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name,
                        name, stack);
                }
            }
        }
        registry.listen("f05_crops_cerublossom", List.of("flowerCerublossom"), event -> {
            appendFluidFlower(recipes, sources, event.stack(), event.name(), 52,
                StarterRecipeMaps.SQUEEZER, "dye_flower_blue", 288, 2000, "9630cdf35a8399e7");
            appendFluidFlower(recipes, sources, event.stack(), event.name(), 53,
                StarterRecipeMaps.JUICER, "dye_flower_blue", 144, 3000, "e8e5d8a1aaf00288");
        });
        registry.listen("f05_crops_cinderpearl", List.of("flowerCinderpearl"), event -> {
            var input = event.stack();
            var maps = List.of(StarterRecipeMaps.SQUEEZER, StarterRecipeMaps.JUICER,
                StarterRecipeMaps.SHREDDER, StarterRecipeMaps.MORTAR);
            String[] names = {"squeezer", "juicer", "shredder", "mortar"};
            String[] hashes = {"6c64d52e63dabdc2", "73c56e018a4d9b38", "a7bae5ad3b1711c5", "61176971cfb69534"};
            String identity = input.itemId().toString().replace(':', '_')
                + (input.components().isEmpty() ? "" : "_" + java.util.HexFormat.of().formatHex(
                    new java.util.TreeMap<>(input.components()).toString()
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            for (int index = 0; index < maps.size(); index++) {
                int line = 62 + index;
                RecipeId id = RecipeId.gt6Modern(names[index] + "/f05_crops_l" + line + "_" + identity);
                var output = new RecipeItemStack(NamespacedId.parse("minecraft:blaze_powder"), 1,
                    Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
                var energy = maps.get(index).equals(StarterRecipeMaps.SHREDDER)
                    ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH;
                recipes.put(id, new UniversalProcessingRecipe(id, maps.get(index),
                    List.of(new RecipeIngredient(FoodMaterialItems.selector(input), 1)),
                    List.of(output), List.of(10000), List.of(), List.of(), 16,
                    new EnergyRequirement(energy, 16), 0, new RecipeFlags(false, true, true)));
                String owner = names[index].substring(0, 1).toUpperCase(java.util.Locale.ROOT)
                    + names[index].substring(1);
                sources.put(id, new FoodRecipeSource(
                    "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-" + line
                        + "-c16-addrecipe1-" + hashes[index],
                    "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java",
                    Integer.toString(line), "RM." + owner + ".addRecipe1", FoodRecipeSource.PINNED_COMMIT));
            }
        });
        registry.listen("f05_crops_shimmerleaf", List.of("flowerShimmerleaf"), event -> {
            appendFluidFlower(recipes, sources, event.stack(), event.name(), 69,
                StarterRecipeMaps.SQUEEZER, "mercury", 144, 2000, "af592fe72260ac80");
            appendFluidFlower(recipes, sources, event.stack(), event.name(), 70,
                StarterRecipeMaps.JUICER, "mercury", 144, 3000, "115609c2ed2b6701");
        });
    }

    private static void appendFluidFlower(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String sourceName,
            int line, org.gt6modern.core.recipe.RecipeMapId map, String fluid, long amount,
            int chance, String hash) {
        String mapName = map.equals(StarterRecipeMaps.SQUEEZER) ? "squeezer" : "juicer";
        String identity = input.itemId().toString().replace(':', '_')
            + (input.components().isEmpty() ? "" : "_" + java.util.HexFormat.of().formatHex(
                new java.util.TreeMap<>(input.components()).toString()
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        RecipeId id = RecipeId.gt6Modern(mapName + "/f05_crops_l" + line + "_"
            + FoodCropRuleCatalog.tag(sourceName).path().replace('/', '_') + "_" + identity);
        var remains = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_12100"), 1,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        recipes.put(id, new UniversalProcessingRecipe(id, map,
            List.of(new RecipeIngredient(FoodMaterialItems.selector(input), 1)),
            List.of(remains), List.of(chance), List.of(),
            List.of(new FluidVolume(FluidId.gt6Modern(fluid), amount)), 16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            new RecipeFlags(false, true, true)));
        String owner = mapName.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + mapName.substring(1);
        sources.put(id, new FoodRecipeSource(
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-" + line
                + "-c16-addrecipe1-" + hash,
            "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java",
            Integer.toString(line), "RM." + owner + ".addRecipe1", FoodRecipeSource.PINNED_COMMIT));
    }
}
