// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** The three missing source-owned steps for the long-distance item pipeline. */
public final class ItemPipelineCraftingRecipeProvider implements DataProvider {
    private static final String SOURCE_HASH = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private final PackOutput output;

    public ItemPipelineCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        recipes.put("platinum_medium_item_pipe", shaped("gt6modern:transport/item_pipe/25202",
            List.of("PPP", "wzh"), Map.of("P", material("plate_curved", "gt6modern:platinum"),
                "w", tool("craftingToolWrench"), "z", tool("craftingToolBendingCylinder"),
                "h", tool("craftingToolHardHammer")),
            "src/main/java/gregapi/tileentity/connectors/MultiTileEntityPipeItem.java", 77, "addItemPipes"));
        recipes.put("segment", shaped("gt6modern:longdistpipe_01", List.of("SPS", "PwP", "SPS"),
            Map.of("S", plasticPlates(), "P", item("gt6modern:transport/item_pipe/25102"),
                "w", tool("craftingToolWrench")),
            "src/main/java/gregtech/loaders/a/Loader_Blocks.java", 181, "CR.shaped"));
        recipes.put("endpoint", shaped("gt6modern:machine/storage_item/10060", List.of("ZPZ", "PMP", "ZPZ"),
            Map.of("Z", plasticPlates(), "P", item("gt6modern:transport/item_pipe/25202"),
                "M", material("casing_machine", "gt6modern:platinum")),
            "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 906, "aRegistry.add"));
        return Collections.unmodifiableMap(recipes);
    }

    private static JsonObject shaped(String resultId, List<String> pattern, Map<String, JsonObject> bindings,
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
        JsonObject result = new JsonObject();
        result.addProperty("id", resultId);
        result.addProperty("count", 1);
        recipe.add("result", result);
        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + path + "#L" + line + "#" + symbol + "@" + SOURCE_HASH);
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", Integer.toString(line));
        source.addProperty("legacySymbol", symbol);
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject plasticPlates() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        JsonArray alternatives = new JsonArray();
        for (var profile : RuleMaterialProfiles.members("Plastic")) {
            if (catalog.supports(profile.materialId(), "plate")) {
                alternatives.add(material("plate", profile.materialId().toString()).get("ingredient"));
            }
        }
        if (alternatives.isEmpty()) throw new IllegalStateException("Pinned ANY.Plastic plates are unavailable");
        return ingredient(alternatives);
    }

    private static JsonObject material(String form, String material) {
        JsonObject value = new JsonObject();
        value.addProperty("type", "neoforge:components");
        value.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject();
        components.addProperty("gt6modern:material_id", material);
        value.add("components", components);
        return ingredient(value);
    }

    private static JsonObject item(String id) {
        JsonObject value = new JsonObject();
        value.addProperty("item", id);
        return ingredient(value);
    }

    private static JsonObject ingredient(JsonElement value) {
        JsonObject binding = new JsonObject();
        binding.add("ingredient", value);
        return binding;
    }

    private static JsonObject tool(String role) {
        JsonObject binding = new JsonObject();
        binding.addProperty("tool", role);
        return binding;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        recipes().forEach((name, recipe) -> writes.add(DataProvider.saveStable(cache, recipe,
            output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/item_pipeline/" + name + ".json"))));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override public String getName() { return "Pinned source item pipeline acquisition recipes"; }
}
