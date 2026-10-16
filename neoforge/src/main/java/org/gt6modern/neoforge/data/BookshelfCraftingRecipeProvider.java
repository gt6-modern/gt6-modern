// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.machine.BookshelfVariant;
import org.gt6modern.core.machine.NativeWoodStorageVariant;

/** Pinned Loader L181–183: six same-species planks and s/f/r tools, without mirroring. */
public final class BookshelfCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public BookshelfCraftingRecipeProvider(PackOutput output) { this.output = output; }

    /** Preserve the original six-entry API and recipe identities. */
    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (BookshelfVariant wood : BookshelfVariant.values()) {
            JsonObject ingredient = new JsonObject();
            ingredient.addProperty("item", wood.planksId().toString());
            recipes.put(wood.woodName(), recipe(ingredient, wood.id().toString(), 181));
        }
        return Map.copyOf(recipes);
    }

    static Map<String, JsonObject> nativeRecipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (var wood : NativeWoodStorageVariant.values()) {
            recipes.put(wood.woodName(), recipe(nativePlankIngredient(wood), wood.bookshelfId().toString(), wood.bookshelfSourceLine()));
        }
        return Map.copyOf(recipes);
    }

    /** Matches the already-registered upstream wood component contract, including explicit variant0. */
    static JsonObject nativePlankIngredient(NativeWoodStorageVariant wood) {
        JsonObject ingredient = new JsonObject();
        if (wood == NativeWoodStorageVariant.BLUE_SPRUCE) {
            ingredient.addProperty("item", wood.planksId().toString());
        } else {
            ingredient.addProperty("type", "neoforge:components");
            ingredient.addProperty("items", wood.planksId().toString());
            JsonObject properties = new JsonObject();
            properties.addProperty("variant", Integer.toString(wood.plankVariant()));
            JsonObject components = new JsonObject();
            components.add("minecraft:block_state", properties);
            ingredient.add("components", components);
            ingredient.addProperty("strict", false);
        }
        return ingredient;
    }

    private static JsonObject recipe(JsonObject ingredient, String id, int sourceLine) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false); // MultiTileEntityRegistry: DEF_REV_NCC, not DEF_REV_NCC_MIR.
        JsonArray pattern = new JsonArray();
        pattern.add("PPP"); pattern.add("sfr"); pattern.add("PPP");
        recipe.add("pattern", pattern);
        JsonObject keys = new JsonObject();
        JsonObject plank = new JsonObject(); plank.add("ingredient", ingredient);
        keys.add("P", plank);
        keys.add("s", tool("craftingToolSaw"));
        keys.add("f", tool("craftingToolFile"));
        keys.add("r", tool("craftingToolSoftHammer"));
        recipe.add("key", keys);
        JsonObject result = new JsonObject(); result.addProperty("id", id); result.addProperty("count", 1);
        recipe.add("result", result);
        JsonObject source = new JsonObject();
        String path = NativeWoodStorageVariant.SOURCE_PATH;
        source.addProperty("sourceEntryKey", "source/" + path + "#L" + sourceLine
            + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", Integer.toString(sourceLine));
        source.addProperty("legacySymbol", "aRegistry.add");
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject tool(String oreName) {
        JsonObject tool = new JsonObject(); tool.addProperty("tool", oreName); return tool;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(Stream.concat(recipes().entrySet().stream(), nativeRecipes().entrySet().stream()).map(entry ->
            DataProvider.saveStable(cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/bookshelf/" + entry.getKey() + ".json")))
            .toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned vanilla and native wood bookshelf recipes"; }
}
