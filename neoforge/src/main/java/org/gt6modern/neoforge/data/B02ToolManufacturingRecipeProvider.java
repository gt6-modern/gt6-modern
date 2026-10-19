// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Source-backed Stone hardhammer bootstrap and Iron hammer-head manufacture, using existing tool state. */
public final class B02ToolManufacturingRecipeProvider implements DataProvider {
    private static final String SOURCE = "src/main/java/gregtech/loaders/a/Loader_Tools.java";
    private static final String PIN = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private final PackOutput output;

    public B02ToolManufacturingRecipeProvider(PackOutput output) { this.output = output; }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        var stone = shaped(285, List.of("XX ", "XXS", "XX "), true);
        var stoneKeys = new JsonObject();
        stoneKeys.add("X", material("stone", "rock_gt"));
        stoneKeys.add("S", item("minecraft:stick"));
        stone.add("key", stoneKeys);
        stone.add("result", hammer("stone"));

        var head = shaped(327, List.of("II ", "IIh", "II "), false);
        var headKeys = new JsonObject();
        headKeys.add("I", item("minecraft:iron_ingot"));
        var tool = new JsonObject();
        tool.addProperty("tool", "craftingToolHardHammer");
        headKeys.add("h", tool);
        head.add("key", headKeys);
        var headResult = result("gt6modern:form_tool_head_hammer");
        var material = new JsonObject();
        material.addProperty("gt6modern:material_id", "gt6modern:iron");
        headResult.add("components", material);
        head.add("result", headResult);

        // D177: the GT crafting table now explicitly selects between this source output
        // and D148's unchanged Prospector for the same head and ordinary wooden stick.
        var iron = recipe(333, "gt6modern:source_shapeless");
        var ingredients = new JsonArray();
        ingredients.add(material("iron", "tool_head_hammer"));
        ingredients.add(item("minecraft:stick"));
        iron.add("ingredients", ingredients);
        iron.add("result", hammer("iron"));
        return CompletableFuture.allOf(save(cache, "stone_hardhammer", stone),
            save(cache, "iron_hammer_head", head), save(cache, "iron_hardhammer", iron));
    }

    private CompletableFuture<?> save(CachedOutput cache, String name, JsonObject recipe) {
        return DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
            .resolve("gt6modern/recipe/b02/" + name + ".json"));
    }

    private static JsonObject shaped(int line, List<String> rows, boolean mirrored) {
        var recipe = recipe(line, "gt6modern:source_crafting");
        var pattern = new JsonArray();
        rows.forEach(pattern::add);
        recipe.add("pattern", pattern);
        recipe.addProperty("mirrored", mirrored);
        return recipe;
    }

    private static JsonObject recipe(int line, String type) {
        var recipe = new JsonObject();
        recipe.addProperty("type", type);
        var source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + SOURCE + "#L" + line + "#HARDHAMMER@" + PIN);
        source.addProperty("legacyPath", SOURCE);
        source.addProperty("legacyLines", Integer.toString(line));
        source.addProperty("legacySymbol", "HARDHAMMER");
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject hammer(String primary) {
        var result = result("gt6modern:standalone_tool_hardhammer");
        var state = new JsonObject();
        state.addProperty("version", 1);
        state.addProperty("primary_material", "gt6modern:" + primary);
        state.addProperty("secondary_material", "gt6modern:wood");
        state.addProperty("maximum_durability", RuleMaterialProfiles.toolDurability(MaterialId.gt6Modern(primary)) * 100);
        state.addProperty("damage", 0);
        state.addProperty("stored_energy", 0);
        state.addProperty("energy_capacity", 0);
        state.addProperty("voltage", 0);
        state.addProperty("mode", "hardhammer");
        var components = new JsonObject();
        components.add("gt6modern:tool_state", state);
        result.add("components", components);
        return result;
    }

    private static JsonObject result(String id) {
        var result = new JsonObject();
        result.addProperty("id", id);
        result.addProperty("count", 1);
        return result;
    }

    private static JsonObject item(String id) {
        var ingredient = new JsonObject();
        ingredient.addProperty("item", id);
        return binding(ingredient);
    }

    private static JsonObject material(String material, String form) {
        var ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", "gt6modern:form_" + form);
        var components = new JsonObject();
        components.addProperty("gt6modern:material_id", "gt6modern:" + material);
        ingredient.add("components", components);
        return binding(ingredient);
    }

    private static JsonObject binding(JsonObject ingredient) {
        var binding = new JsonObject();
        binding.add("ingredient", ingredient);
        return binding;
    }

    @Override public String getName() { return "B02 tool manufacturing recipes"; }
}
