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
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;

/**
 * Source-owned long distance fluid pipeline recipes through the native crafting manager.
 */
public final class FluidPipelineCraftingRecipeProvider implements DataProvider {
    private static final String SOURCE_HASH = "3703e40308c8c030763fd6297dea8b210d2a77b1";

    private final PackOutput output;

    public FluidPipelineCraftingRecipeProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        recipes().forEach((name, recipe) -> writes.add(save(cache, name, recipe)));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    static Map<String, JsonObject> recipes() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        List<TransportCatalogEntry> mediumPipes = mediumFluidPipes();

        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        recipes.put("stainless_steel", segment(catalog, mediumPipes, 26162, 182));
        recipes.put("tungsten", segment(catalog, mediumPipes, 26202, 183));
        recipes.put("adamantium", segment(catalog, mediumPipes, 26302, 184));
        recipes.put("draconium", segment(catalog, mediumPipes, 26382, 185));
        recipes.put("endpoint_10061", endpoint(catalog, mediumPipes));
        return Collections.unmodifiableMap(recipes);
    }

    private static JsonObject segment(CompleteContentCatalog catalog,
                                      List<TransportCatalogEntry> mediumPipes,
                                      int legacyItemId,
                                      int legacyLine) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false);

        JsonArray pattern = new JsonArray();
        pattern.add("SPS");
        pattern.add("PwP");
        pattern.add("SPS");
        recipe.add("pattern", pattern);

        JsonObject key = new JsonObject();
        key.add("S", plasticPlates(catalog));
        key.add("P", legacyItemId == 26202 ? tungstenMediumPipelineInput(mediumPipes) : pipeInput(mediumPipes, legacyItemId));
        key.add("w", toolInput("craftingToolWrench"));
        recipe.add("key", key);

        JsonObject result = new JsonObject();
        result.addProperty("id", "gt6modern:long_distance_fluid_pipeline/"
            + resultSegmentName(legacyItemId));
        result.addProperty("count", 1);
        recipe.add("result", result);

        recipe.add("source", source(
            "src/main/java/gregtech/loaders/a/Loader_Blocks.java",
            "CR.shaped",
            legacyLine));
        return recipe;
    }

    private static JsonObject endpoint(CompleteContentCatalog catalog,
                                       List<TransportCatalogEntry> mediumPipes) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false);

        JsonArray pattern = new JsonArray();
        pattern.add("ZPZ");
        pattern.add("PMP");
        pattern.add("ZPZ");
        recipe.add("pattern", pattern);

        JsonObject key = new JsonObject();
        key.add("Z", plasticPlates(catalog));
        key.add("P", tungstenMediumPipelineInput(mediumPipes));
        key.add("M", tungstenCasingInput(catalog));
        recipe.add("key", key);

        JsonObject result = new JsonObject();
        result.addProperty("id", "gt6modern:machine/fluid_tank/10061");
        result.addProperty("count", 1);
        recipe.add("result", result);

        recipe.add("source", source(
            "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
            "aRegistry.add",
            907));
        return recipe;
    }

    private static JsonObject source(String path, String symbol, int legacyLine) {
        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + path + "#L" + legacyLine
            + "#" + symbol + "@" + SOURCE_HASH);
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", Integer.toString(legacyLine));
        source.addProperty("legacySymbol", symbol);
        return source;
    }

    private static String resultSegmentName(int legacyItemId) {
        return switch (legacyItemId) {
            case 26162 -> "stainless_steel";
            case 26202 -> "tungsten";
            case 26302 -> "adamantium";
            case 26382 -> "draconium";
            default -> throw new IllegalStateException("Unsupported pipeline legacy item id: " + legacyItemId);
        };
    }

    private static List<TransportCatalogEntry> mediumFluidPipes() {
        List<TransportCatalogEntry> entries = new ArrayList<>();
        for (TransportCatalogEntry entry : CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE)) {
            if ("medium".equals(entry.variant())) {
                entries.add(entry);
            }
        }
        return entries;
    }

    private static JsonObject plasticPlates(CompleteContentCatalog catalog) {
        JsonArray values = new JsonArray();
        for (RuleMaterialProfile profile : RuleMaterialProfiles.members("Plastic")) {
            MaterialId materialId = profile.materialId();
            if (catalog.supports(materialId, "plate")) {
                values.add(materialIngredient("plate", materialId.toString()));
            }
        }
        if (values.isEmpty()) {
            throw new IllegalStateException("Pinned ANY.Plastic plates are unavailable");
        }
        return ingredient(values);
    }

    private static JsonObject pipeInput(List<TransportCatalogEntry> mediumPipes, int legacyItemId) {
        JsonArray values = new JsonArray();
        for (TransportCatalogEntry entry : mediumPipes) {
            if (entry.legacyId() == legacyItemId) {
                values.add(item(entry.id().toString()));
            }
        }
        if (values.isEmpty()) {
            throw new IllegalStateException("Pinned medium fluid pipe item " + legacyItemId + " is unavailable");
        }
        return ingredient(values);
    }

    private static JsonObject tungstenMediumPipelineInput(List<TransportCatalogEntry> mediumPipes) {
        JsonArray values = new JsonArray();
        for (RuleMaterialProfile profile : RuleMaterialProfiles.members("W")) {
            MaterialId materialId = profile.materialId();
            for (TransportCatalogEntry entry : mediumPipes) {
                if (materialId.equals(entry.materialId())) {
                    values.add(item(entry.id().toString()));
                }
            }
        }
        if (values.isEmpty()) {
            throw new IllegalStateException("Pinned ANY.W medium fluid pipes are unavailable");
        }
        return ingredient(values);
    }

    private static JsonObject tungstenCasingInput(CompleteContentCatalog catalog) {
        JsonArray values = new JsonArray();
        for (RuleMaterialProfile profile : RuleMaterialProfiles.members("W")) {
            MaterialId materialId = profile.materialId();
            if (catalog.supports(materialId, "casing_machine")) {
                values.add(materialIngredient("casing_machine", materialId.toString()));
            }
        }
        if (values.isEmpty()) {
            throw new IllegalStateException("Pinned ANY.W machine casings are unavailable");
        }
        return ingredient(values);
    }

    private static JsonObject item(String itemId) {
        JsonObject value = new JsonObject();
        value.addProperty("item", itemId);
        return value;
    }

    private static JsonObject materialIngredient(String form, String material) {
        JsonObject value = new JsonObject();
        value.addProperty("type", "neoforge:components");
        value.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject();
        components.addProperty("gt6modern:material_id", material);
        value.add("components", components);
        return value;
    }

    private static JsonObject ingredient(JsonElement value) {
        JsonObject binding = new JsonObject();
        binding.add("ingredient", value);
        return binding;
    }

    private static JsonObject toolInput(String name) {
        JsonObject binding = new JsonObject();
        binding.addProperty("tool", name);
        return binding;
    }

    private CompletableFuture<?> save(CachedOutput cache, String name, JsonObject recipe) {
        return DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
            .resolve("gt6modern/recipe/fluid_pipeline/" + name + ".json"));
    }

    @Override
    public String getName() {
        return "Pinned source fluid pipeline crafting recipes";
    }
}
