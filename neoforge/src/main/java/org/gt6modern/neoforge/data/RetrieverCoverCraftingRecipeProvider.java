// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.MaterialFormKeys;

/** Registered consumer recipe and reset. Natural LV-piston/circuit manufacture remains B02 work.
 * MultiItemTechnological L170 crafting and L135 fresh single-cover reset, pinned 3703e403. */
public final class RetrieverCoverCraftingRecipeProvider implements DataProvider {
    private static final String SOURCE = "src/main/java/gregtech/items/MultiItemTechnological.java";
    private static final String PIN = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String RESULT = "gt6modern:standalone_multi_item_technological_1031";
    private final PackOutput output;

    public RetrieverCoverCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        JsonObject crafting = new JsonObject();
        crafting.addProperty("type", "gt6modern:source_crafting");
        crafting.addProperty("mirrored", false); // CR.DEF_REV does not include MIR.
        JsonArray pattern = new JsonArray();
        List.of("RPR", "CQC").forEach(pattern::add);
        crafting.add("pattern", pattern);
        JsonObject keys = new JsonObject();
        JsonObject plate = new JsonObject();
        plate.addProperty("type", "neoforge:components");
        plate.addProperty("items", MaterialFormKeys.formItemId("plate_curved").toString());
        JsonObject components = new JsonObject();
        components.addProperty("gt6modern:material_id", "gt6modern:electrum");
        plate.add("components", components);
        keys.add("R", binding(plate));
        keys.add("P", binding(item("gt6modern:standalone_multi_item_technological_12061")));
        JsonObject circuit = new JsonObject();
        circuit.addProperty("tag", "gt6modern:circuit3");
        keys.add("C", binding(circuit));
        keys.add("Q", binding(item("gt6modern:standalone_multi_item_technological_1023")));
        crafting.add("key", keys);
        crafting.add("result", result());
        crafting.add("source", source(170, "CR.shaped"));

        JsonObject reset = new JsonObject();
        reset.addProperty("type", "gt6modern:source_shapeless");
        JsonArray ingredients = new JsonArray();
        ingredients.add(binding(item(RESULT)));
        reset.add("ingredients", ingredients);
        reset.add("result", result()); // A fresh fixed output, never copy input components.
        reset.add("source", source(135, "CR.shapeless"));
        return Map.of("1031", crafting, "reset_1031", reset);
    }

    private static JsonObject item(String id) {
        JsonObject ingredient = new JsonObject(); ingredient.addProperty("item", id); return ingredient;
    }
    private static JsonObject binding(JsonObject ingredient) {
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }
    private static JsonObject result() {
        JsonObject result = new JsonObject();
        result.addProperty("id", RESULT); result.addProperty("count", 1); return result;
    }
    private static JsonObject source(int line, String symbol) {
        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + SOURCE + "#L" + line + "#" + symbol + "@" + PIN);
        source.addProperty("legacyPath", SOURCE);
        source.addProperty("legacyLines", Integer.toString(line));
        source.addProperty("legacySymbol", symbol);
        return source;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(
            cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/retriever_cover/" + entry.getKey() + ".json")
        )).toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned Retriever1031 Cover crafting"; }
}
