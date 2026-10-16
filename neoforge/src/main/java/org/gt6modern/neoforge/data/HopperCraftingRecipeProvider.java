// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.machine.MaterialHopperVariant;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** All L145/L146 products with source craftingChest providers and real tool remainders. */
public final class HopperCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public HopperCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (var variant : MaterialHopperVariant.all()) {
            var entry = variant.entry();
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            recipe.addProperty("mirrored", false);
            JsonArray pattern = new JsonArray();
            (variant.ordinary() ? List.of("PwP", "XCX", " Xh") : List.of("PCP", "XCX", "wXh")).forEach(pattern::add);
            recipe.add("pattern", pattern);
            JsonObject keys = new JsonObject();
            JsonArray chests = new JsonArray();
            chests.add(item("minecraft:chest").get("ingredient"));
            chests.add(item("minecraft:trapped_chest").get("ingredient"));
            JsonObject chestBinding = new JsonObject(); chestBinding.add("ingredient", chests);
            keys.add("C", chestBinding);
            keys.add("P", component(variant, "plate"));
            keys.add("X", component(variant, "plate_curved"));
            keys.add("w", tool("craftingToolWrench"));
            keys.add("h", tool("craftingToolHardHammer"));
            recipe.add("key", keys);
            JsonObject result = new JsonObject();
            result.addProperty("id", entry.id().toString()); result.addProperty("count", 1);
            recipe.add("result", result);
            JsonObject source = new JsonObject();
            source.addProperty("sourceEntryKey", "source/" + entry.sourcePath() + "#L" + entry.sourceLine()
                + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1");
            source.addProperty("legacyPath", entry.sourcePath());
            source.addProperty("legacyLines", Integer.toString(entry.sourceLine()));
            source.addProperty("legacySymbol", "aRegistry.add");
            recipe.add("source", source);
            String name = (variant.ordinary() ? "material_hopper/" : "queue_hopper/") + variant.materialId().value().path();
            if (recipes.putIfAbsent(name, recipe) != null) throw new IllegalStateException("Repeated Hopper/Queue Hopper recipe " + name);
        }
        if (recipes.size() != 120) throw new IllegalStateException("Expected all 120 Hopper/Queue Hopper products");
        return Map.copyOf(recipes);
    }

    private static JsonObject item(String id) {
        JsonObject ingredient = new JsonObject(); ingredient.addProperty("item", id);
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }
    private static JsonObject tool(String oreName) {
        JsonObject binding = new JsonObject(); binding.addProperty("tool", oreName); return binding;
    }
    private static JsonObject component(MaterialHopperVariant variant, String form) {
        JsonElement ingredient;
        if ("ANY.W".equals(variant.entry().materialExpression())) {
            JsonArray alternatives = new JsonArray();
            for (var profile : RuleMaterialProfiles.members("W")) alternatives.add(materialIngredient(form, profile.materialId()));
            if (alternatives.isEmpty()) throw new IllegalStateException("Missing ANY.W members");
            ingredient = alternatives;
        } else ingredient = materialIngredient(form, variant.materialId());
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }
    private static JsonObject materialIngredient(String form, MaterialId material) {
        if (!CompleteContentCatalog.loadDefault().supports(material, form)) throw new IllegalStateException("Missing Hopper/Queue Hopper input " + material + "/" + form);
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject(); components.addProperty("gt6modern:material_id", material.toString());
        ingredient.add("components", components); return ingredient;
    }
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(
            cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/" + entry.getKey() + ".json"))).toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned 60 material hoppers and 60 queue hoppers"; }
}
