// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Source-owned mould acquisition through the real native crafting manager. */
public final class FormingCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public FormingCraftingRecipeProvider(PackOutput output) { this.output = output; }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        var recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        var rows = new JsonArray();
        rows.add("hf"); rows.add("xP");
        recipe.add("pattern", rows);
        recipe.addProperty("mirrored", false);
        var keys = new JsonObject();
        keys.add("h", tool("craftingToolHardHammer"));
        keys.add("f", tool("craftingToolFile"));
        keys.add("x", tool("craftingToolWireCutter"));
        var plate = new JsonObject();
        plate.addProperty("type", "neoforge:components");
        plate.addProperty("items", "gt6modern:form_plate_double");
        var components = new JsonObject();
        components.addProperty("gt6modern:material_id", "gt6modern:tungsten_carbide");
        plate.add("components", components);
        var plateKey = new JsonObject();
        plateKey.add("ingredient", plate);
        keys.add("P", plateKey);
        recipe.add("key", keys);
        var result = new JsonObject();
        result.addProperty("id", "gt6modern:standalone_multi_item_technological_10000");
        result.addProperty("count", 1);
        recipe.add("result", result);
        var source = new JsonObject();
        String path = "src/main/java/gregtech/items/MultiItemTechnological.java";
        source.addProperty("sourceEntryKey", "source/" + path + "#L184#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", "184");
        source.addProperty("legacySymbol", "CR.shaped");
        recipe.add("source", source);
        List<CompletableFuture<?>> writes = new ArrayList<>();
        writes.add(save(cache, "mould_empty", recipe));
        // L218-254 / L294-330: the same exact source cutting tree, with different item identities.
        int[][] cuts = {
            {6,0,0,218}, {30,0,1,219}, {25,0,2,220}, {27,0,5,221}, {29,0,8,222}, {4,0,7,223},
            {3,27,0,225}, {7,27,1,226}, {2,27,2,227}, {31,27,5,228},
            {14,6,0,230}, {16,6,1,231}, {20,6,2,232}, {19,6,5,233},
            {23,4,0,235}, {26,4,1,236}, {24,4,2,237}, {5,4,5,238}, {28,4,8,239},
            {18,30,0,241}, {17,30,1,242}, {21,30,2,243}, {15,30,5,244}, {22,30,8,245},
            {1,29,0,247}, {8,29,1,248},
            {9,25,0,250}, {10,25,1,251}, {11,25,2,252}, {12,25,5,253}, {13,25,8,254}
        };
        for (int base : new int[] {10000, 10200}) {
            for (int[] cut : cuts) {
                shaped(writes, cache, "mould_" + (base + cut[0]), base + cut[0],
                    cut[3] + (base == 10200 ? 76 : 0), position('x', cut[2]),
                    Map.of("x", tool("craftingToolWireCutter"), "P", item(base + cut[1])));
            }
        }
        var steel = new JsonArray();
        var catalog = CompleteContentCatalog.loadDefault();
        for (var member : RuleMaterialProfiles.members("Steel")) {
            if (catalog.supports(member.materialId(), "plate_double")) {
                steel.add(materialIngredient("plate_double", member.materialId().toString()));
            }
        }
        if (steel.isEmpty()) throw new IllegalStateException("Pinned ANY.Steel double plates are unavailable");
        shaped(writes, cache, "mould_10200", 10200, 260, List.of("hf", "xP"),
            Map.of("h", tool("craftingToolHardHammer"), "f", tool("craftingToolFile"),
                "x", tool("craftingToolWireCutter"), "P", ingredient(steel)));
        shaped(writes, cache, "mould_10800", 10800, 336, List.of("hf", "xP"),
            Map.of("h", tool("craftingToolHardHammer"), "f", tool("craftingToolFile"),
                "x", tool("craftingToolWireCutter"), "P", material("plate_double", "stainless_steel")));
        int[] hammerSlots = {0, 1, 2, 5, 8};
        for (int i = 0; i < hammerSlots.length; i++) {
            shaped(writes, cache, "mould_" + (10801 + i), 10801 + i, 344 + i,
                position('h', hammerSlots[i]), Map.of("h", tool("craftingToolHardHammer"), "P", item(10800)));
        }
        shaped(writes, cache, "mould_10900", 10900, 364, List.of(" R ", "RhR", " R "),
            Map.of("h", tool("craftingToolHardHammer"), "R", material("stick", "stainless_steel")));
        var slicerKeys = Map.of("f", tool("craftingToolFile"), "s", tool("craftingToolSaw"),
            "O", item(10900), "B", material("plate_tiny", "stainless_steel"));
        shaped(writes, cache, "mould_10901", 10901, 374, List.of("B f", "BO ", "B s"), slicerKeys);
        shaped(writes, cache, "mould_10902", 10902, 375, List.of(" Bf", "BOB", " Bs"), slicerKeys);
        shaped(writes, cache, "mould_10907", 10907, 380, List.of("fB ", "BRs", " O "),
            Map.of("f", tool("craftingToolFile"), "s", tool("craftingToolSaw"), "O", item(10900),
                "B", material("plate_tiny", "stainless_steel"), "R", material("ring", "stainless_steel")));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }
    private CompletableFuture<?> save(CachedOutput cache, String name, JsonObject recipe) {
        return DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
            .resolve("gt6modern/recipe/forming/" + name + ".json"));
    }
    private void shaped(List<CompletableFuture<?>> writes, CachedOutput cache, String name,
                        int resultId, int line, List<String> pattern, Map<String, JsonObject> bindings) {
        var recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        var rows = new JsonArray();
        pattern.forEach(rows::add);
        recipe.add("pattern", rows);
        recipe.addProperty("mirrored", false); // CR.DEF_REV does not include MIR.
        var keys = new JsonObject();
        bindings.entrySet().stream().sorted(Map.Entry.comparingByKey())
            .forEach(entry -> keys.add(entry.getKey(), entry.getValue()));
        recipe.add("key", keys);
        var result = new JsonObject();
        result.addProperty("id", "gt6modern:standalone_multi_item_technological_" + resultId);
        result.addProperty("count", 1);
        recipe.add("result", result);
        var source = new JsonObject();
        String path = "src/main/java/gregtech/items/MultiItemTechnological.java";
        source.addProperty("sourceEntryKey", "source/" + path + "#L" + line
            + "#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", Integer.toString(line));
        source.addProperty("legacySymbol", "CR.shaped");
        recipe.add("source", source);
        writes.add(save(cache, name, recipe));
    }
    private static List<String> position(char tool, int index) {
        char[] cells = "    P    ".toCharArray();
        cells[index] = tool;
        return List.of(new String(cells, 0, 3), new String(cells, 3, 3), new String(cells, 6, 3));
    }
    private static JsonObject material(String form, String material) {
        return ingredient(materialIngredient(form, "gt6modern:" + material));
    }
    private static JsonObject materialIngredient(String form, String material) {
        var value = new JsonObject();
        value.addProperty("type", "neoforge:components");
        value.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        var components = new JsonObject();
        components.addProperty("gt6modern:material_id", material);
        value.add("components", components);
        return value;
    }
    private static JsonObject item(int meta) {
        var value = new JsonObject();
        value.addProperty("item", "gt6modern:standalone_multi_item_technological_" + meta);
        return ingredient(value);
    }
    private static JsonObject ingredient(JsonElement value) {
        var binding = new JsonObject();
        binding.add("ingredient", value);
        return binding;
    }
    private static JsonObject tool(String name) {
        var binding = new JsonObject();
        binding.addProperty("tool", name);
        return binding;
    }
    @Override public String getName() { return "Pinned source forming crafting recipes"; }
}

