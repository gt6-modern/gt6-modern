// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.machine.BookshelfVariant;

/** Pinned Loader_MultiTileEntities L181: six same-species planks and s/f/r tools. */
public final class BookshelfCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;

    public BookshelfCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (BookshelfVariant wood : BookshelfVariant.values()) {
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            // MultiTileEntityRegistry.add uses DEF_REV_NCC, not DEF_REV_NCC_MIR.
            recipe.addProperty("mirrored", false);
            JsonArray pattern = new JsonArray();
            pattern.add("PPP"); pattern.add("sfr"); pattern.add("PPP");
            recipe.add("pattern", pattern);
            JsonObject keys = new JsonObject();
            JsonObject plank = new JsonObject();
            JsonObject item = new JsonObject();
            item.addProperty("item", wood.planksId().toString());
            plank.add("ingredient", item);
            keys.add("P", plank);
            keys.add("s", tool("craftingToolSaw"));
            keys.add("f", tool("craftingToolFile"));
            keys.add("r", tool("craftingToolSoftHammer"));
            recipe.add("key", keys);
            JsonObject result = new JsonObject();
            result.addProperty("id", wood.id().toString());
            result.addProperty("count", 1);
            recipe.add("result", result);
            JsonObject source = new JsonObject();
            String path = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
            source.addProperty("sourceEntryKey", "source/" + path
                + "#L181#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1");
            source.addProperty("legacyPath", path);
            source.addProperty("legacyLines", "181");
            source.addProperty("legacySymbol", "aRegistry.add");
            recipe.add("source", source);
            recipes.put(wood.woodName(), recipe);
        }
        return Map.copyOf(recipes);
    }

    private static JsonObject tool(String oreName) {
        JsonObject tool = new JsonObject();
        tool.addProperty("tool", oreName);
        return tool;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry ->
            DataProvider.saveStable(cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/bookshelf/" + entry.getKey() + ".json")))
            .toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() { return "Pinned six vanilla wood bookshelf recipes"; }
}
