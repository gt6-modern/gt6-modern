// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.EnergyTypeId;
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
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Remaining direct Crops registrations after the helper and extraction catalogs. */
final class FoodCropRemainingDirectRuleCatalog {
    private static final String FILE = "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java";
    private static final List<FluidId> WATERS = List.of(FluidId.parse("minecraft:water"),
        FluidId.gt6Modern("potion_mineralwater"), FluidId.gt6Modern("distilled_water"),
        FluidId.gt6Modern("spectral_dew"));

    private FoodCropRemainingDirectRuleCatalog() {}

    static void append(List<RecipeItemStack> registrations, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        for (var input : registrations) {
            if (has(input, "flowerDesertNova")) {
                addExtraction(recipes, sources, input, 57, StarterRecipeMaps.SQUEEZER, 7000, 100);
                addExtraction(recipes, sources, input, 58, StarterRecipeMaps.JUICER, 9000, 75);
            }
            if (has(input, "bamboo")) add(recipes, sources, input, 76, StarterRecipeMaps.COKE_OVEN,
                StarterEnergyTypes.HEAT, 0, 1800, 0, 1,
                List.of(material("charcoal", "stick", 1)), List.of(10000), List.of(),
                List.of(fluid("creosote", 50)), "addRecipe1", "888bba4a4bb6568c", "bamboo");
            if (has(input, "baleGrass")) add(recipes, sources, input, 121, StarterRecipeMaps.DRYING,
                StarterEnergyTypes.HEAT, 16, 360, 0, 1, List.of(baleDry()), List.of(10000), List.of(),
                List.of(fluid("distilled_water", 180)), "addRecipe1", "16356127aecda9a3", "bale_grass");
            if (has(input, "itemGrass")) add(recipes, sources, input, 138, StarterRecipeMaps.DRYING,
                StarterEnergyTypes.HEAT, 16, 40, 0, 1, List.of(item(12001, 1)), List.of(10000), List.of(),
                List.of(fluid("distilled_water", 20)), "addRecipe1", "4151b94900a27abd", "grass");
            if (has(input, "cropHemp")) {
                addLoom(recipes, sources, input, 310, 10, 4, item("gt6modern:machine/placeable/32011", 1),
                    "b6b7b849201d216e");
                addLoom(recipes, sources, input, 311, 0, 9, item("minecraft:white_wool", 1),
                    "f84a3df8386e2e8d");
                addLoom(recipes, sources, input, 312, 1, 3, item("minecraft:string", 1),
                    "e72714ab8d7484ad");
            }
            if (has(input, "cropFlax")) {
                addLoom(recipes, sources, input, 316, 0, 4, item("minecraft:white_wool", 1),
                    "0d1695efac9617aa");
                addLoom(recipes, sources, input, 317, 1, 2, item("minecraft:string", 1),
                    "316ca9f3c40d5a2e");
            }
            if (has(input, "cropHops")) addWaterMixes(recipes, sources, input, 377, "mash_hops",
                "47574bee41614ca0");
            addDryFirst(registrations, recipes, sources, input, "cropTobacco", "leafTobaccoDried", 381,
                "bc961963136d2f23");
            addDryFirst(registrations, recipes, sources, input, "cropCoca", "leafCocaDried", 385,
                "185cac7608668264");
            addDryFirst(registrations, recipes, sources, input, "budCannabis", "budCannabisDried", 389,
                "88a798068d0dbd61");
            addDryFirst(registrations, recipes, sources, input, "leafCannabis", "leafCannabisDried", 393,
                "cedec0334d65a944");
            if (has(input, "cropCorn")) addWaterMixes(recipes, sources, input, 456, "mash_corn",
                "aca9aae41d90bac6");
            if (has(input, "cropDevilishMaize")) addWaterMixes(recipes, sources, input, 463, "mash_corn",
                "ee1a1146af72dee5");
            if (has(input, "cropApple") && !has(input, "cropAppleWhite") && !has(input, "cropCrabapple")) {
                add(recipes, sources, input, 493, StarterRecipeMaps.BATH, StarterEnergyTypes.ELECTRICITY,
                    0, 128, 0, 1, List.of(item("minecraft:golden_apple", 1)), List.of(10000),
                    List.of(fluid("molten_gold", 8000)), List.of(), "addRecipe1", "bb736155e34e47fb", "apple");
            }
            addDry(recipes, sources, input, "cropPomegranate", 716, 101, "6f41aa6fd01fed3b");
            addDry(recipes, sources, input, "cropGrapeRed", 746, 67, "718bb338dd0b30e4");
            addDry(recipes, sources, input, "cropGrapePurple", 751, 71, "42df4f8d504dbb7d");
            addDry(recipes, sources, input, "cropGrapeWhite", 756, 64, "a32bef565e9affe5");
            addDry(recipes, sources, input, "cropGrapeGreen", 761, 61, "b55e1bcb1c9b9e85");
            if (has(input, "cropCarrot") || has(input, "cropWildcarrots"))
                addPacking(recipes, sources, input, 798, 31004, "396b03c2666e4a57");
            if (has(input, "cropPotato")) for (var wood : RuleMaterialProfiles.members("Wood")) {
                FoodMaterialItems.resolve(wood.materialId(), "stick", 1).ifPresent(stick ->
                    addTwoItems(recipes, sources, input, stick, 810, StarterRecipeMaps.BOXINATOR,
                        item(32700, 1), "5685632d8b264f4f", wood.materialId().value().path()));
            }
            if (has(input, "cropTomato") && !input.itemId().equals(item(20, 1).itemId())) {
                add(recipes, sources, input, 819, StarterRecipeMaps.BATH, StarterEnergyTypes.ELECTRICITY,
                    0, 16, 0, 1, List.of(item(20, 1)), List.of(10000),
                    List.of(fluid("rainbowsap", 100)), List.of(), "addRecipe1", "006753b39dc09b79", "tomato");
            }
            if (has(input, "cropCucumber")) for (String vinegar : List.of(
                    "vinegar", "applevinegar", "canevinegar", "ricevinegar")) {
                add(recipes, sources, input, 827, StarterRecipeMaps.BATH, StarterEnergyTypes.ELECTRICITY,
                    0, 16, 0, 1, List.of(item(42, 1)), List.of(10000), List.of(fluid(vinegar, 50)),
                    List.of(), "addRecipe1", "916af426cc62aed5", "cucumber_" + vinegar);
            }
            if (has(input, "cropSpiceleaf")) addPacking(recipes, sources, input, 866, 31003,
                "8aa8c529142ba6eb");
        }
    }

    private static void addExtraction(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, int line,
            RecipeMapId map, int chance, long amount) {
        String hash = line == 57 ? "ffc5936d4083f6c4" : "bc348727eabc175e";
        add(recipes, sources, input, line, map, StarterEnergyTypes.KINETIC_PUSH, 16, 16, 0, 1,
            List.of(item("minecraft:green_dye", 2)), List.of(chance), List.of(),
            List.of(fluid("cactuswater", amount)), "addRecipe1", hash, "desert_nova");
    }

    private static void addLoom(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, int line, int selector,
            long count, RecipeItemStack output, String hash) {
        add(recipes, sources, input, line, StarterRecipeMaps.LOOM, StarterEnergyTypes.ELECTRICITY,
            16, 16, selector, count, List.of(output), List.of(10000), List.of(), List.of(),
            "addRecipe2", hash, "loom");
    }

    private static void addWaterMixes(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, int line, String output, String hash) {
        for (var water : WATERS) add(recipes, sources, input, line, StarterRecipeMaps.MIXER,
            StarterEnergyTypes.ELECTRICITY, 16, 16, 0, 1, List.of(), List.of(),
            List.of(new FluidVolume(water, 250)), List.of(fluid(output, 250)), "addRecipe1", hash,
            water.toString().replace(':', '_'));
    }

    private static void addDryFirst(List<RecipeItemStack> registrations,
            Map<RecipeId, UniversalProcessingRecipe> recipes, Map<RecipeId, FoodRecipeSource> sources,
            RecipeItemStack input, String rawName, String driedName, int line, String hash) {
        if (!has(input, rawName)) return;
        registrations.stream().filter(stack -> has(stack, driedName)).findFirst().ifPresent(output ->
            add(recipes, sources, input, line, StarterRecipeMaps.DRYING, StarterEnergyTypes.HEAT,
                16, 50, 0, 1, List.of(withCount(output, 1)), List.of(10000), List.of(),
                List.of(fluid("distilled_water", 25)), "addRecipe1", hash, rawName));
    }

    private static void addDry(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String name,
            int line, int output, String hash) {
        if (has(input, name)) add(recipes, sources, input, line, StarterRecipeMaps.DRYING,
            StarterEnergyTypes.HEAT, 16, 100, 0, 1, List.of(item(output, 1)), List.of(10000),
            List.of(), List.of(fluid("distilled_water", 50)), "addRecipe1", hash, name);
    }

    private static void addPacking(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, int line, int output, String hash) {
        addTwoItems(recipes, sources, input, item(31000, 1), line, StarterRecipeMaps.BOXINATOR,
            item(output, 1), hash, "pill");
    }

    private static void addTwoItems(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, RecipeItemStack second,
            int line, RecipeMapId map, RecipeItemStack output, String hash, String suffix) {
        String identity = identity(input);
        RecipeId id = RecipeId.gt6Modern(map.value().path() + "/f05_crop_l" + line + "_"
            + suffix.toLowerCase(java.util.Locale.ROOT) + "_" + identity);
        var recipe = new UniversalProcessingRecipe(id, map,
            List.of(ingredient(input, 1), new RecipeIngredient(FoodMaterialItems.selector(second), 1)),
            List.of(output), List.of(10000), List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
            new RecipeFlags(false, true, true));
        put(recipes, sources, recipe, source(line, 16, map, "addRecipe2", hash));
    }

    private static void add(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, int line,
            RecipeMapId map, EnergyTypeId energyType, long energy, long ticks, int selector, long count,
            List<RecipeItemStack> outputs, List<Integer> chances, List<FluidVolume> fluidInputs,
            List<FluidVolume> fluidOutputs, String operation, String hash, String suffix) {
        RecipeId id = RecipeId.gt6Modern(map.value().path() + "/f05_crop_l" + line + "_"
            + suffix.toLowerCase(java.util.Locale.ROOT) + "_" + identity(input));
        var recipe = new UniversalProcessingRecipe(id, map, List.of(ingredient(input, count)), outputs,
            chances, fluidInputs, fluidOutputs, ticks, new EnergyRequirement(energyType, energy), 0,
            new RecipeFlags(false, true, true), selector);
        put(recipes, sources, recipe, source(line, column(line), map, operation, hash));
    }

    private static void put(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, UniversalProcessingRecipe recipe, FoodRecipeSource source) {
        var previous = recipes.putIfAbsent(recipe.id(), recipe);
        if (previous != null && !previous.equals(recipe))
            throw new IllegalArgumentException("Conflicting remaining crop recipe " + recipe.id());
        sources.put(recipe.id(), source);
    }

    private static FoodRecipeSource source(int line, int column, RecipeMapId map, String operation, String hash) {
        return new FoodRecipeSource("recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-"
            + line + "-c" + column + "-" + operation.toLowerCase(java.util.Locale.ROOT) + "-" + hash,
            FILE, Integer.toString(line), "RM." + owner(map.value().path()) + "." + operation,
            FoodRecipeSource.PINNED_COMMIT);
    }

    private static String owner(String map) {
        var result = new StringBuilder();
        boolean upper = true;
        for (char character : map.toCharArray()) {
            if (character == '_') { upper = true; continue; }
            result.append(upper ? Character.toUpperCase(character) : character);
            upper = false;
        }
        return result.toString();
    }

    private static int column(int line) {
        return switch (line) {
            case 76 -> 15;
            case 121, 138, 381, 385, 389, 393, 716, 746, 751, 756, 761 -> 13;
            case 493, 819, 827 -> 11;
            case 377 -> 12;
            case 57, 58, 798, 810, 866 -> 16;
            default -> 20;
        };
    }

    private static boolean has(RecipeItemStack stack, String name) {
        return stack.tags().contains(FoodCropRuleCatalog.tag(name));
    }
    private static String identity(RecipeItemStack input) {
        return input.itemId().toString().replace(':', '_') + (input.components().isEmpty() ? "" : "_"
            + java.util.HexFormat.of().formatHex(new java.util.TreeMap<>(input.components()).toString()
                .getBytes(StandardCharsets.UTF_8)));
    }
    private static RecipeIngredient ingredient(RecipeItemStack input, long count) {
        return new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), count);
    }
    private static RecipeItemStack withCount(RecipeItemStack stack, long count) {
        return new RecipeItemStack(stack.itemId(), count, Set.of(), stack.components(),
            stack.componentPatch(), stack.materialForm());
    }
    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(org.gt6modern.core.material.MaterialId.gt6Modern(material), form, count)
            .orElseThrow();
    }
    private static RecipeItemStack item(int metadata, long count) {
        return item("gt6modern:standalone_multi_item_food_" + metadata, count);
    }
    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
    private static RecipeItemStack baleDry() {
        var components = Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"1\"}");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:bale_grass"), 1, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(FluidId.parse(id.contains(":") ? id : "gt6modern:" + id), amount);
    }
}
