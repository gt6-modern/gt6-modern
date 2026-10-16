// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Unregistered source preparation only. Catalog inputs are not natural manufacturing proof. */
public final class DrainCoverCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public DrainCoverCraftingRecipeProvider(PackOutput output) { this.output = output; }
    static Map<String, JsonObject> recipes() {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false); // CR.DEF_REV is DEF|REV, without MIR.
        JsonArray pattern = new JsonArray();
        List.of("RRR", "RwR", "RRR").forEach(pattern::add);
        recipe.add("pattern", pattern);
        JsonObject keys = new JsonObject();
        JsonArray iron = new JsonArray();
        // Use the actual pinned iron/steel family, never a synthetic tag or all-metal substitute.
        for (var profile : RuleMaterialProfiles.members("Iron")) iron.add(material("stick", profile.materialId()));
        if (iron.isEmpty()) throw new IllegalStateException("Missing ANY.Iron sticks");
        keys.add("R", binding(iron));
        keys.add("w", tool("craftingToolWrench"));
        recipe.add("key", keys);
        JsonObject result = new JsonObject();
        result.addProperty("id", "gt6modern:standalone_multi_item_technological_1020");
        result.addProperty("count", 1);
        recipe.add("result", result);
        JsonObject source = new JsonObject();
        String path = "src/main/java/gregtech/items/MultiItemTechnological.java";
        source.addProperty("sourceEntryKey", "source/" + path + "#L159#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", "159");
        source.addProperty("legacySymbol", "CR.shaped");
        recipe.add("source", source);
        return Map.of("1020", recipe);
    }
    private static JsonObject material(String form, MaterialId material) {
        if (!CompleteContentCatalog.loadDefault().supports(material, form))
            throw new IllegalStateException("Missing source ingredient " + material + "/" + form);
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject();
        components.addProperty("gt6modern:material_id", material.toString());
        ingredient.add("components", components);
        return ingredient;
    }
    private static JsonObject binding(JsonElement ingredient) {
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }
    private static JsonObject tool(String role) {
        JsonObject binding = new JsonObject(); binding.addProperty("tool", role); return binding;
    }
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(
            cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/drain_cover/" + entry.getKey() + ".json")
        )).toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned Drain1020 cover source preparation"; }
}
