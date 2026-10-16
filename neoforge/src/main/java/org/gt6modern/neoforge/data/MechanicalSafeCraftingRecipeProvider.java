// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.machine.CatalogMechanicalSafeRuntime;

/** Loader_MultiTileEntities L134, instantiated by all 60 pinned metalset calls. */
public final class MechanicalSafeCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public MechanicalSafeCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!CatalogMechanicalSafeRuntime.handles(entry)) continue;
            MaterialId material = MaterialId.parse(entry.materialId());
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            // MultiTileEntityRegistry.add uses DEF_REV_NCC, without MIR.
            recipe.addProperty("mirrored", false);
            JsonArray pattern = new JsonArray();
            pattern.add("PGP"); pattern.add("GOS"); pattern.add("PGP");
            recipe.add("pattern", pattern);
            JsonObject keys = new JsonObject();
            keys.add("P", component(entry, "plate_quintuple"));
            keys.add("G", component(entry, "gear_gt_small"));
            keys.add("O", component(entry, "gear_gt"));
            keys.add("S", component(entry, "stick"));
            recipe.add("key", keys);
            JsonObject result = new JsonObject();
            result.addProperty("id", entry.id().toString());
            result.addProperty("count", 1);
            recipe.add("result", result);
            JsonObject source = new JsonObject();
            String path = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
            source.addProperty("sourceEntryKey", "source/" + path
                + "#L134#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1");
            source.addProperty("legacyPath", path);
            source.addProperty("legacyLines", "134");
            source.addProperty("legacySymbol", "aRegistry.add");
            recipe.add("source", source);
            if (recipes.putIfAbsent(material.value().path(), recipe) != null) {
                throw new IllegalStateException("Duplicate Mechanical Safe material: " + material);
            }
        }
        if (recipes.size() != 60) throw new IllegalStateException("Expected all 60 Mechanical Safe recipes");
        return Map.copyOf(recipes);
    }

    private static JsonObject component(MachineCatalogEntry entry, String form) {
        JsonElement ingredient;
        if ("ANY.W".equals(entry.materialExpression())) {
            JsonArray alternatives = new JsonArray();
            // Source ANY.java:133 accepts both regular and sintered tungsten independently per slot.
            for (var profile : RuleMaterialProfiles.members("W")) {
                alternatives.add(materialIngredient(form, profile.materialId()));
            }
            if (alternatives.isEmpty()) throw new IllegalStateException("Missing ANY.W safe component members");
            ingredient = alternatives;
        } else {
            ingredient = materialIngredient(form, MaterialId.parse(entry.materialId()));
        }
        JsonObject binding = new JsonObject();
        binding.add("ingredient", ingredient);
        return binding;
    }

    private static JsonObject materialIngredient(String form, MaterialId material) {
        if (!CompleteContentCatalog.loadDefault().supports(material, form)) {
            throw new IllegalStateException("Missing safe component: " + material + "/" + form);
        }
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject();
        components.addProperty("gt6modern:material_id", material.toString());
        ingredient.add("components", components);
        return ingredient;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(
            cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/mechanical_safe/" + entry.getKey() + ".json")))
            .toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned 60 Mechanical Safe material recipes"; }
}
