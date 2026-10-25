// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Pinned assemblies from supplied parts and fresh-stack resets, not upstream manufacture. */
public final class SensorCraftingRecipeProvider implements DataProvider {
    static final String LEGACY = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private final PackOutput output;

    public SensorCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> result = new LinkedHashMap<>();
        add(result, "thermometer", 31000, 1979, "WRW/RXR/WPW", item("gt6modern:standalone_multi_item_random_tools_10000"), null);
        add(result, "luminometer", 31002, 1980, "WGW/YXY/WPW", any("Si", "plate"), any("Cu", "wire_fine"));
        add(result, "chronometer", 31003, 1981, "WGW/GXG/WPW", item("minecraft:clock"), null);
        add(result, "gibblometer", 31001, 1982, "WPW/BXB/WPW", any("SiO2", "gem"), null);
        add(result, "kilogibblometer", 31023, 1983, "WPW/BXB/WPW", any("Diamond", "gem"), null);
        add(result, "itemometer", 31004, 1984, "WYW/BXB/WPW", item("minecraft:light_weighted_pressure_plate"), chest());
        add(result, "stackometer", 31005, 1985, "WYW/BXB/WPW", item("minecraft:heavy_weighted_pressure_plate"), chest());
        add(result, "fluidometer", 31006, 1986, "WYW/BXB/WPW", item("minecraft:stone_pressure_plate"), item("minecraft:bucket"));
        add(result, "bucketometer", 31007, 1987, "WYW/BXB/WPW", item("minecraft:light_weighted_pressure_plate"), item("minecraft:bucket"));
        add(result, "kilobucketometer", 31022, 1988, "WYW/BXB/WPW", item("minecraft:heavy_weighted_pressure_plate"), item("minecraft:bucket"));
        add(result, "lightweightometer", 31010, 1989, "WPW/BXB/WPW", tag("minecraft:wooden_pressure_plates"), null);
        add(result, "mediumweightometer", 31011, 1990, "WPW/BXB/WPW", item("minecraft:stone_pressure_plate"), null);
        add(result, "heavyweightometer", 31012, 1991, "WPW/BXB/WPW", item("minecraft:light_weighted_pressure_plate"), null);
        add(result, "superheavyweightometer", 31013, 1992, "WPW/BXB/WPW", item("minecraft:heavy_weighted_pressure_plate"), null);
        add(result, "tpsmeter", 31016, 1993, "WGW/XXX/WPW", item("minecraft:clock"), null);
        add(result, "playercounter", 31017, 1994, "WGW/CXC/WPW", item("minecraft:stone_pressure_plate"), null);
        add(result, "progressmeter", 31018, 1995, "WGW/CXC/WPW", material("brass", "gear_gt_small"), null);
        add(result, "electrometer", 31015, 1997, "WGW/YXY/WPW", item("gt6modern:standalone_multi_item_random_tools_10003"), any("Cu", "wire_gt01"));
        add(result, "laserometer", 31021, 1999, "WGW/YXY/WPW", item("gt6modern:standalone_multi_item_technological_12141"), any("Cu", "wire_fine"));
        return Collections.unmodifiableMap(result);
    }

    private static void add(Map<String, JsonObject> recipes, String name, int id, int line,
            String pattern, JsonElement center, JsonElement side) {
        String sensor = "gt6modern:machine/sensor/" + id;
        var assembly = recipe("source_crafting", "aRegistry.add", sensor, line);
        var rows = new JsonArray();
        List.of(pattern.split("/")).forEach(rows::add);
        assembly.add("pattern", rows);
        assembly.addProperty("mirrored", false);
        var key = new JsonObject();
        // Only symbols used by the source shape are ingredients, not its unused key declarations.
        for (char symbol : pattern.replace("/", "").toCharArray()) {
            if (key.has(String.valueOf(symbol))) continue;
            JsonElement ingredient = switch (symbol) {
                case 'W' -> material("red_alloy", "wire_fine");
                case 'P' -> material("tin_alloy", "plate_double");
                case 'B' -> material("tin_alloy", "bolt");
                case 'G' -> tag("c:glass_blocks/colorless");
                case 'R' -> item("minecraft:redstone");
                case 'C' -> item("minecraft:comparator");
                case 'X' -> center;
                case 'Y' -> java.util.Objects.requireNonNull(side);
                default -> throw new IllegalArgumentException("Unknown sensor recipe symbol " + symbol);
            };
            key.add(String.valueOf(symbol), binding(ingredient));
        }
        assembly.add("key", key);
        recipes.put(name, assembly);
        var reset = recipe("source_shapeless", "CR.shapeless", sensor, line);
        var ingredients = new JsonArray();
        ingredients.add(binding(item(sensor)));
        reset.add("ingredients", ingredients);
        recipes.put(name + "_reset", reset);
    }

    private static JsonObject recipe(String type, String symbol, String sensor, int line) {
        var recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:" + type);
        var result = new JsonObject();
        result.addProperty("id", sensor);
        result.addProperty("count", 1);
        recipe.add("result", result);
        var source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + LEGACY + "#L" + line + "#" + symbol
            + "@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", LEGACY);
        source.addProperty("legacyLines", Integer.toString(line));
        source.addProperty("legacySymbol", symbol);
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject binding(JsonElement ingredient) {
        var binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }

    private static JsonObject item(String id) {
        var value = new JsonObject(); value.addProperty("item", id); return value;
    }

    private static JsonObject tag(String id) {
        var value = new JsonObject(); value.addProperty("tag", id); return value;
    }

    private static JsonArray chest() {
        var alternatives = new JsonArray();
        alternatives.add(item("minecraft:chest"));
        alternatives.add(item("minecraft:trapped_chest"));
        return alternatives;
    }

    private static JsonElement material(String name, String form) {
        return resolved(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(name), form, 1).orElseThrow());
    }

    private static JsonArray any(String group, String form) {
        var alternatives = new JsonArray();
        RuleMaterialProfiles.members(group).stream()
            .map(profile -> CatalogRecipeFormResolver.resolve(profile.materialId(), form, 1))
            .flatMap(java.util.Optional::stream).map(SensorCraftingRecipeProvider::resolved)
            .distinct().forEach(alternatives::add);
        if (alternatives.isEmpty()) throw new IllegalStateException("No actual sensor input provider for ANY." + group + "/" + form);
        return alternatives;
    }

    private static JsonObject resolved(RecipeItemStack stack) {
        if (stack.components().isEmpty()) return item(stack.itemId().toString());
        var ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", stack.itemId().toString());
        var components = new JsonObject();
        stack.components().forEach((key, json) -> components.add(key.toString(), JsonParser.parseString(json)));
        ingredient.add("components", components);
        return ingredient;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(cache,
            entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/sensor/" + entry.getKey() + ".json"))).toArray(CompletableFuture[]::new));
    }

    @Override public String getName() { return "Pinned nineteen sensor assemblies and fresh-stack resets"; }
}
