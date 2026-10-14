// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.MaterialFormKeys;

/** Source acquisition and fresh-stack resets for the four B04 Filter blocks. */
public final class FilterBlockCraftingRecipeProvider implements DataProvider {
    private static final String SOURCE_HASH = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String MACHINES = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String COVERS = "src/main/java/gregtech/items/MultiItemTechnological.java";
    private static final String ITEM_PIPE = "gt6modern:transport/item_pipe/25102";
    private static final String FLUID_PIPE = "gt6modern:transport/fluid_pipe/26262";
    private final PackOutput output;

    public FilterBlockCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        recipes.put("items", filter(30256, 1963, List.of(" hY", "ZMZ", "Yw "), false, false));
        recipes.put("fluids", filter(30257, 1964, List.of("Xh ", "ZMZ", " wX"), false, true));
        recipes.put("items_fluids", filter(30258, 1965, List.of("XhY", "ZMF", "YwX"), true, false));
        recipes.put("prefix", filter(30259, 1967, List.of("XZY", "hMw", "YZX"), true, false));
        String[] names = {"items", "fluids", "items_fluids", "prefix"};
        int[] lines = {1963, 1964, 1965, 1967};
        for (int index = 0; index < names.length; index++) {
            recipes.put("reset_" + names[index], reset(machine(30256 + index), MACHINES, lines[index]));
        }
        recipes.put("blank_cover", shaped(cover(1000), List.of("Sh", "Pd"), Map.of(
            "S", material("screw", "aluminium"), "P", material("plate", "aluminium"),
            "h", tool("craftingToolHardHammer"), "d", tool("craftingToolScrewdriver")), COVERS, 139, "CR.shaped"));
        recipes.put("item_filter_cover", shaped(cover(1023), List.of(" Z ", "ZQZ", " Z "), Map.of(
            "Z", material("foil", "zinc"), "Q", item(cover(1000))), COVERS, 162, "CR.shaped"));
        recipes.put("fluid_filter_cover", shaped(cover(1024), List.of("Z Z", " Q ", "Z Z"), Map.of(
            "Z", material("foil", "zinc"), "Q", item(cover(1000))), COVERS, 163, "CR.shaped"));
        recipes.put("reset_item_filter_cover", reset(cover(1023), filterCover(1023), COVERS, 133));
        recipes.put("reset_fluid_filter_cover", reset(cover(1024), filterCover(1024), COVERS, 134));
        recipes.put("electrum_medium_item_pipe", pipe(ITEM_PIPE, "electrum", "MultiTileEntityPipeItem", 77));
        recipes.put("galvanized_medium_fluid_pipe", pipe(FLUID_PIPE, "steel_galvanized", "MultiTileEntityPipeFluid", 94));
        return Collections.unmodifiableMap(recipes);
    }

    private static JsonObject filter(int id, int line, List<String> pattern, boolean robust, boolean fluidOnly) {
        Map<String, JsonObject> keys = new LinkedHashMap<>();
        keys.put("M", material(robust ? "casing_machine_double" : "casing_machine", "steel_galvanized"));
        keys.put("Z", filterCover(fluidOnly ? 1024 : 1023));
        keys.put("h", tool("craftingToolHardHammer"));
        keys.put("w", tool("craftingToolWrench"));
        if (id != 30256) keys.put("X", item(FLUID_PIPE));
        if (id != 30257) keys.put("Y", item(ITEM_PIPE));
        if (id == 30258) keys.put("F", filterCover(1024));
        return shaped(machine(id), pattern, keys, MACHINES, line, "aRegistry.add");
    }

    private static JsonObject pipe(String result, String material, String sourceClass, int line) {
        return shaped(result, List.of("PPP", "wzh"), Map.of(
            "P", material("plate_curved", material), "w", tool("craftingToolWrench"),
            "z", tool("craftingToolBendingCylinder"), "h", tool("craftingToolHardHammer")),
            "src/main/java/gregapi/tileentity/connectors/" + sourceClass + ".java", line,
            sourceClass.equals("MultiTileEntityPipeItem") ? "addItemPipes" : "addFluidPipes");
    }

    private static JsonObject shaped(String result, List<String> pattern, Map<String, JsonObject> bindings,
                                      String path, int line, String symbol) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false);
        JsonArray rows = new JsonArray();
        pattern.forEach(rows::add);
        recipe.add("pattern", rows);
        JsonObject keys = new JsonObject();
        bindings.entrySet().stream().sorted(Map.Entry.comparingByKey())
            .forEach(entry -> keys.add(entry.getKey(), entry.getValue()));
        recipe.add("key", keys);
        recipe.add("result", result(result));
        recipe.add("source", source(path, line, symbol));
        return recipe;
    }

    private static JsonObject reset(String item, String path, int line) {
        return reset(item, item(item), path, line);
    }

    private static JsonObject reset(String item, JsonObject input, String path, int line) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_shapeless");
        JsonArray ingredients = new JsonArray();
        ingredients.add(input);
        recipe.add("ingredients", ingredients);
        recipe.add("result", result(item));
        recipe.add("source", source(path, line, "CR.shapeless"));
        return recipe;
    }

    private static JsonObject source(String path, int line, String symbol) {
        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + path + "#L" + line + "#" + symbol + "@" + SOURCE_HASH);
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", Integer.toString(line));
        source.addProperty("legacySymbol", symbol);
        return source;
    }

    private static JsonObject material(String form, String material) {
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject();
        components.addProperty("gt6modern:material_id", "gt6modern:" + material);
        ingredient.add("components", components);
        JsonObject binding = new JsonObject();
        binding.add("ingredient", ingredient);
        return binding;
    }

    private static JsonObject item(String id) {
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("item", id);
        JsonObject binding = new JsonObject();
        binding.add("ingredient", ingredient);
        return binding;
    }

    /** Catalog and detached functional covers are the same source IL.Cover_Filter identity. */
    private static JsonObject filterCover(int id) {
        JsonArray alternatives = new JsonArray();
        alternatives.add(item(cover(id)).get("ingredient"));
        alternatives.add(item("gt6modern:" + (id == 1023 ? "item" : "fluid") + "_filter_cover").get("ingredient"));
        JsonObject binding = new JsonObject();
        binding.add("ingredient", alternatives);
        return binding;
    }

    private static JsonObject tool(String role) {
        JsonObject binding = new JsonObject();
        binding.addProperty("tool", role);
        return binding;
    }

    private static JsonObject result(String id) {
        JsonObject result = new JsonObject();
        result.addProperty("id", id);
        result.addProperty("count", 1);
        return result;
    }

    private static String cover(int id) { return "gt6modern:standalone_multi_item_technological_" + id; }
    private static String machine(int id) { return "gt6modern:machine/storage_item/" + id; }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        recipes().forEach((name, recipe) -> writes.add(DataProvider.saveStable(cache, recipe,
            output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/filter_blocks/" + name + ".json"))));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override public String getName() { return "Pinned source Filter block acquisition and reset recipes"; }
}
