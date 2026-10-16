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
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** The complete pinned L132/L133/L138 products, using the existing source crafting/tool contract. */
public final class ChestLockerCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public ChestLockerCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (var variant : MaterialChestLockerVariant.all()) {
            var entry = variant.entry();
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            recipe.addProperty("mirrored", false);
            JsonArray pattern = new JsonArray();
            (variant.woodChest() ? List.of("sSw", "RCR", "SSS") : variant.metalChest() ? List.of("sPw", "RSR", "PPP") : List.of("SdS", "LCL", "TMT")).forEach(pattern::add);
            recipe.add("pattern", pattern);
            JsonObject keys = new JsonObject();
            keys.add("S", component(variant, "stick"));
            if (variant.chest()) {
                if (variant.woodChest()) {
                    JsonArray chests = new JsonArray();
                    chests.add(item("minecraft:chest").get("ingredient"));
                    chests.add(item("minecraft:trapped_chest").get("ingredient"));
                    JsonObject binding = new JsonObject(); binding.add("ingredient", chests);
                    keys.add("C", binding);
                } else keys.add("P", component(variant, "plate"));
                keys.add("s", tool("craftingToolSaw"));
                keys.add("w", tool("craftingToolWrench"));
                keys.add("R", component(variant, "ring"));
            } else {
                keys.add("d", tool("craftingToolScrewdriver"));
                keys.add("T", component(variant, "screw"));
                keys.add("M", component(variant, "casing_machine"));
                // LoaderItemData L551 is the clean base-game craftingLeather provider.
                keys.add("L", item("minecraft:leather"));
                int offset = entry.legacyId() - 7300;
                keys.add("C", item("gt6modern:machine/storage_item/" + (offset == 0 ? "0177" : offset)));
            }
            recipe.add("key", keys);
            JsonObject result = new JsonObject();
            result.addProperty("id", entry.id().toString()); result.addProperty("count", 1);
            recipe.add("result", result);
            JsonObject source = new JsonObject();
            String path = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
            source.addProperty("sourceEntryKey", "source/" + path + "#L" + entry.sourceLine()
                + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1");
            source.addProperty("legacyPath", path);
            source.addProperty("legacyLines", Integer.toString(entry.sourceLine()));
            source.addProperty("legacySymbol", "aRegistry.add");
            recipe.add("source", source);
            String name = (variant.woodChest() ? "reinforced_wood_chest/" : variant.metalChest() ? "material_chest/" : "material_locker/")
                + variant.materialId().value().path();
            if (recipes.putIfAbsent(name, recipe) != null) throw new IllegalStateException("Repeated Chest/Locker recipe " + name);
        }
        if (recipes.size() != 180) throw new IllegalStateException("Expected all 180 Chest/Locker products");
        return Map.copyOf(recipes);
    }

    private static JsonObject item(String id) {
        JsonObject ingredient = new JsonObject(); ingredient.addProperty("item", id);
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }
    private static JsonObject tool(String oreName) {
        JsonObject binding = new JsonObject(); binding.addProperty("tool", oreName); return binding;
    }
    private static JsonObject component(MaterialChestLockerVariant variant, String form) {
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
        if (!CompleteContentCatalog.loadDefault().supports(material, form)) throw new IllegalStateException("Missing Chest/Locker input " + material + "/" + form);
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
    @Override public String getName() { return "Pinned 60 metal chests, 60 reinforced wood chests and 60 ordinary lockers"; }
}
