// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Unregistered source preparation. Blank1000 production is a separate acquisition dependency. */
public final class CraftingCoverCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public CraftingCoverCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false); // CR.DEF_REV has no MIR flag.
        JsonArray pattern = new JsonArray(); pattern.add("C"); pattern.add("Q");
        recipe.add("pattern", pattern);
        JsonObject keys = new JsonObject();
        keys.add("C", item("minecraft:crafting_table"));
        keys.add("Q", item("gt6modern:standalone_multi_item_technological_1000"));
        recipe.add("key", keys);
        JsonObject result = new JsonObject();
        result.addProperty("id", "gt6modern:standalone_multi_item_technological_1001");
        result.addProperty("count", 1); recipe.add("result", result);
        JsonObject source = new JsonObject();
        String path = "src/main/java/gregtech/items/MultiItemTechnological.java";
        source.addProperty("sourceEntryKey", "source/" + path + "#L140#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", "140");
        source.addProperty("legacySymbol", "CR.shaped"); recipe.add("source", source);
        return Map.of("1001", recipe);
    }

    private static JsonObject item(String id) {
        JsonObject ingredient = new JsonObject(); ingredient.addProperty("item", id);
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(
            cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/crafting_cover/" + entry.getKey() + ".json")
        )).toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned Crafting Cover1001 source preparation"; }
}
