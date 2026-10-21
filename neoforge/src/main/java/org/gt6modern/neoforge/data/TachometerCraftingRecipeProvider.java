// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.MaterialFormKeys;

/** Source assembly from supplied B02 parts, plus the source fresh-stack reset; not upstream acquisition. */
public final class TachometerCraftingRecipeProvider implements DataProvider {
    static final String SENSOR = "gt6modern:machine/sensor/31019";
    static final String HANDHELD = "gt6modern:standalone_multi_item_random_tools_10004";
    static final String LEGACY = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private final PackOutput output;

    public TachometerCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        var assembly = recipe("source_crafting", "aRegistry.add");
        var rows = new JsonArray();
        List.of("WGW", "YXY", "WPW").forEach(rows::add);
        assembly.add("pattern", rows);
        assembly.addProperty("mirrored", false);
        var key = new JsonObject();
        key.add("W", material("wire_fine", "red_alloy"));
        key.add("G", binding("tag", "c:glass_blocks/colorless"));
        key.add("Y", material("gear_gt", "brass"));
        key.add("P", material("plate_double", "tin_alloy"));
        key.add("X", binding("item", HANDHELD));
        assembly.add("key", key);
        var reset = recipe("source_shapeless", "CR.shapeless");
        var ingredients = new JsonArray();
        ingredients.add(binding("item", SENSOR));
        reset.add("ingredients", ingredients);
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        recipes.put("tachometer", assembly);
        recipes.put("tachometer_reset", reset);
        return java.util.Collections.unmodifiableMap(recipes);
    }

    private static JsonObject recipe(String type, String symbol) {
        var recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:" + type);
        var result = new JsonObject();
        result.addProperty("id", SENSOR);
        result.addProperty("count", 1);
        recipe.add("result", result);
        var source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + LEGACY + "#L1998#" + symbol
            + "@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", LEGACY);
        source.addProperty("legacyLines", "1998");
        source.addProperty("legacySymbol", symbol);
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject binding(String kind, String id) {
        var ingredient = new JsonObject(); ingredient.addProperty(kind, id);
        var binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }

    private static JsonObject material(String form, String name) {
        var ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        var components = new JsonObject();
        components.addProperty("gt6modern:material_id", "gt6modern:" + name);
        ingredient.add("components", components);
        var binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(cache,
            entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/" + entry.getKey() + ".json"))).toArray(CompletableFuture[]::new));
    }

    @Override public String getName() { return "Pinned Tachometer assembly and fresh-stack reset"; }
}
