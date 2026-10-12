// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;

/** Native source-shaped acquisition for Storage Inserter 32751. */
public final class StorageInserterCraftingRecipeProvider implements DataProvider {
    private static final String SOURCE_HASH = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String SOURCE_PATH = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";

    private final PackOutput output;

    public StorageInserterCraftingRecipeProvider(PackOutput output) {
        this.output = output;
    }

    static Map<String, JsonObject> recipes() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false);

        JsonArray pattern = new JsonArray();
        pattern.add("PhP");
        pattern.add("SDE");
        pattern.add("PwP");
        recipe.add("pattern", pattern);

        JsonObject key = new JsonObject();
        key.add("P", steelQuadruplePipes());
        key.add("S", gems(catalog, "Sapphire"));
        key.add("D", gems(catalog, "Diamond"));
        key.add("E", gems(catalog, "Emerald"));
        key.add("h", tool("craftingToolHardHammer"));
        key.add("w", tool("craftingToolWrench"));
        recipe.add("key", key);

        JsonObject result = new JsonObject();
        result.addProperty("id", "gt6modern:machine/storage_item/32751");
        result.addProperty("count", 1);
        recipe.add("result", result);

        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + SOURCE_PATH
            + "#L153#aRegistry.add@" + SOURCE_HASH);
        source.addProperty("legacyPath", SOURCE_PATH);
        source.addProperty("legacyLines", "153");
        source.addProperty("legacySymbol", "aRegistry.add");
        recipe.add("source", source);
        return Map.of("storage_inserter", recipe);
    }

    private static JsonObject steelQuadruplePipes() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        JsonArray alternatives = new JsonArray();
        for (RuleMaterialProfile profile : RuleMaterialProfiles.members("Steel")) {
            catalog.find(TransportKind.FLUID_PIPE, profile.materialId(), "quadruple")
                .ifPresent(entry -> alternatives.add(item(entry.id().toString())));
        }
        if (alternatives.isEmpty()) {
            throw new IllegalStateException("Pinned ANY.Steel quadruple fluid pipes are unavailable");
        }
        return ingredient(alternatives);
    }

    private static JsonObject gems(CompleteContentCatalog catalog, String group) {
        JsonArray alternatives = new JsonArray();
        for (RuleMaterialProfile profile : RuleMaterialProfiles.members(group)) {
            MaterialId material = profile.materialId();
            // The shared canonical providers carry ordinary Diamond and Emerald
            // (LoaderUnificationTargets.java:1291-1292); do not invent form variants.
            CatalogMaterialBindings.vanillaItem(material, "gem")
                .ifPresent(id -> alternatives.add(item(id.toString())));
            if (catalog.supports(material, "gem")) {
                JsonObject gem = new JsonObject();
                gem.addProperty("type", "neoforge:components");
                gem.addProperty("items", MaterialFormKeys.formItemId("gem").toString());
                JsonObject components = new JsonObject();
                components.addProperty("gt6modern:material_id", material.toString());
                gem.add("components", components);
                alternatives.add(gem);
            }
        }
        if (alternatives.isEmpty()) {
            throw new IllegalStateException("Pinned ANY." + group + " ordinary gems are unavailable");
        }
        return ingredient(alternatives);
    }

    private static JsonObject item(String id) {
        JsonObject value = new JsonObject();
        value.addProperty("item", id);
        return value;
    }

    private static JsonObject ingredient(JsonArray alternatives) {
        JsonObject binding = new JsonObject();
        binding.add("ingredient", alternatives);
        return binding;
    }

    private static JsonObject tool(String name) {
        JsonObject binding = new JsonObject();
        binding.addProperty("tool", name);
        return binding;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return DataProvider.saveStable(cache, recipes().get("storage_inserter"),
            output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/storage_inserter.json"));
    }

    @Override
    public String getName() {
        return "Pinned source Storage Inserter crafting recipe";
    }
}
