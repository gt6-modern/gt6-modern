// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;

/** The two pinned universal relay recipes. Supplied T3 circuits still have deferred upstream manufacture. */
public final class UniversalExtenderCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public UniversalExtenderCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        return Map.of(
            "universal_extender", recipe(30255, 1960, List.of("XRY", "CMG", "YSX")),
            "universal_bridge", recipe(30755, 1975, List.of("SYR", "XMX", "CYG")));
    }

    private static JsonObject recipe(int id, int line, List<String> rows) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false);
        JsonArray pattern = new JsonArray(); rows.forEach(pattern::add); recipe.add("pattern", pattern);
        JsonObject keys = new JsonObject();
        keys.add("M", material("casing_machine_quadruple"));
        keys.add("S", material("spring"));
        keys.add("G", material("gear_gt"));
        keys.add("R", material("rotor"));
        // Both are canonical OP.pipeMedium targets in the pinned factories. Do not
        // fabricate a Platinum fluid pipe or copy the already-owned25202 recipe.
        keys.add("X", pipe(TransportKind.FLUID_PIPE, "stainless_steel"));
        keys.add("Y", pipe(TransportKind.ITEM_PIPE, "platinum"));
        var circuit = CompleteContentCatalog.loadDefault().standaloneItems().stream()
            .filter(entry -> entry.legacyIdentity().equals("MultiItemTechnological:30303"))
            .findFirst().orElseThrow();
        keys.add("C", item("gt6modern:" + circuit.registryPath()));
        recipe.add("key", keys);
        JsonObject result = new JsonObject();
        result.addProperty("id", "gt6modern:machine/placeable/" + id);
        result.addProperty("count", 1); recipe.add("result", result);
        String path = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + path + "#L" + line
            + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", Integer.toString(line));
        source.addProperty("legacySymbol", "aRegistry.add");
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject material(String form) {
        MaterialId material = MaterialId.gt6Modern("stainless_steel");
        if (!CompleteContentCatalog.loadDefault().supports(material, form))
            throw new IllegalStateException("Missing source stainless-steel " + form);
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject(); components.addProperty("gt6modern:material_id", material.toString());
        ingredient.add("components", components);
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }

    private static JsonObject pipe(TransportKind kind, String material) {
        return item(CompleteTransportCatalog.loadDefault().find(kind, MaterialId.gt6Modern(material), "medium")
            .orElseThrow().id().toString());
    }

    private static JsonObject item(String id) {
        JsonObject ingredient = new JsonObject(); ingredient.addProperty("item", id);
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        recipes().forEach((name, json) -> writes.add(DataProvider.saveStable(cache, json,
            output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve("gt6modern/recipe/b04/" + name + ".json"))));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned universal extender and bridge crafting recipes"; }
}
