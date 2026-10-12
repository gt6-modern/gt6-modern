// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Pinned Bin32709 acquisition; the admin-only Dump32710 has no crafting recipe. */
public final class EnderGarbageBinCraftingRecipeProvider implements DataProvider {
    private static final String LEGACY_PATH =
        "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String LEGACY_COMMIT = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private final PackOutput output;

    public EnderGarbageBinCraftingRecipeProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return DataProvider.saveStable(cache, recipeJson(),
            output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/ender_garbage_bin/32709.json"));
    }

    static JsonObject recipeJson() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false);
        JsonArray pattern = new JsonArray();
        List.of("OOO", "OXO", "PPP").forEach(pattern::add);
        recipe.add("pattern", pattern);

        JsonObject key = new JsonObject();
        key.add("O", ingredient(plate(catalog, MaterialId.gt6Modern("obsidian"))));
        JsonArray ironPlates = new JsonArray();
        RuleMaterialProfiles.members("Iron").stream()
            .map(profile -> profile.materialId()).sorted()
            .filter(material -> catalog.supports(material, "plate"))
            .forEach(material -> ironPlates.add(plate(catalog, material)));
        if (ironPlates.isEmpty()) {
            throw new IllegalStateException("Pinned ANY.Iron plates are unavailable");
        }
        key.add("P", ingredient(ironPlates));
        // LoaderUnificationTargets L1289 supplies a vanilla item, not a form_gem variant.
        String eyeItem = CatalogMaterialBindings.vanillaItem(MaterialId.gt6Modern("ender_eye"), "gem")
            .orElseThrow(() -> new IllegalStateException("Missing canonical EnderEye gem provider"))
            .toString();
        JsonObject eye = new JsonObject();
        eye.addProperty("item", eyeItem);
        key.add("X", ingredient(eye));
        recipe.add("key", key);

        JsonObject result = new JsonObject();
        result.addProperty("id", "gt6modern:machine/storage_item/32709");
        result.addProperty("count", 1);
        recipe.add("result", result);
        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + LEGACY_PATH + "#L2232#aRegistry.add@" + LEGACY_COMMIT);
        source.addProperty("legacyPath", LEGACY_PATH);
        source.addProperty("legacyLines", "2232");
        source.addProperty("legacySymbol", "aRegistry.add");
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject plate(CompleteContentCatalog catalog, MaterialId material) {
        if (!catalog.supports(material, "plate")) {
            throw new IllegalStateException("Missing source plate: " + material);
        }
        JsonObject value = new JsonObject();
        value.addProperty("type", "neoforge:components");
        value.addProperty("items", MaterialFormKeys.formItemId("plate").toString());
        JsonObject components = new JsonObject();
        components.addProperty(MaterialFormKeys.materialIdComponent().toString(), material.toString());
        value.add("components", components);
        return value;
    }

    private static JsonObject ingredient(JsonElement value) {
        JsonObject binding = new JsonObject();
        binding.add("ingredient", value);
        return binding;
    }

    @Override
    public String getName() {
        return "Pinned source Ender Garbage Bin crafting recipe";
    }
}
