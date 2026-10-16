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
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.gt6modern.core.machine.MaterialDrawerMassVariant;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** All L140/L141 products, consuming the actual same-material metal Chest and source tools. */
public final class DrawerMassCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public DrawerMassCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (var variant : MaterialDrawerMassVariant.all()) {
            var entry = variant.entry();
            var chest = MachineCatalog.loadDefault().get(variant.metalChestId())
                .flatMap(MaterialChestLockerVariant::forEntry).orElseThrow();
            if (!chest.metalChest() || !chest.materialId().equals(variant.materialId())) {
                throw new IllegalStateException("Missing same-material metal Chest for " + entry.id());
            }
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            recipe.addProperty("mirrored", false);
            JsonArray pattern = new JsonArray();
            (variant.drawer() ? List.of("CTC", "TdT", "CTC") : List.of("TCT", "wMd", "TCT")).forEach(pattern::add);
            recipe.add("pattern", pattern);
            JsonObject keys = new JsonObject();
            keys.add("C", item(variant.metalChestId().toString()));
            keys.add("T", component(variant, "screw"));
            keys.add("d", tool("craftingToolScrewdriver"));
            if (variant.standardMassStorage()) {
                keys.add("M", component(variant, "casing_machine"));
                keys.add("w", tool("craftingToolWrench"));
            }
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
            String name = (variant.drawer() ? "material_drawer/" : "standard_mass_storage/") + variant.materialId().value().path();
            if (recipes.putIfAbsent(name, recipe) != null) throw new IllegalStateException("Repeated Drawer/Mass Storage recipe " + name);
        }
        if (recipes.size() != 120) throw new IllegalStateException("Expected all 120 Drawer/Mass Storage products");
        return Map.copyOf(recipes);
    }

    private static JsonObject item(String id) {
        JsonObject ingredient = new JsonObject(); ingredient.addProperty("item", id);
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }
    private static JsonObject tool(String oreName) {
        JsonObject binding = new JsonObject(); binding.addProperty("tool", oreName); return binding;
    }
    private static JsonObject component(MaterialDrawerMassVariant variant, String form) {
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
        if (!CompleteContentCatalog.loadDefault().supports(material, form)) throw new IllegalStateException("Missing Drawer/Mass Storage input " + material + "/" + form);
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
    @Override public String getName() { return "Pinned 60 compartment drawers and 60 standard mass storages"; }
}
