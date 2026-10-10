// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;

/**
 * Source-owned bounded quadruple and nonuple fluid pipe bundle crafting
 * recipes through the native crafting manager. Pack mirrors the unconditional
 * OP.pipeQuadruple 2x2 / OP.pipeNonuple 3x3 recipe; unpack mirrors the
 * single-ingredient shapeless downcraft.
 */
public final class FluidPipeBundleCraftingRecipeProvider implements DataProvider {
    private static final String SOURCE_HASH = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String SOURCE_PATH = "src/main/java/gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java";
    private static final String PACK_SYMBOL = "addFluidPipes";
    private static final String UNPACK_SYMBOL = "CR.shapeless";
    private static final int PACK_LINE = 97;
    private static final int UNPACK_LINE = 100;
    private static final int NONUPLE_PACK_LINE = 98;
    private static final int NONUPLE_UNPACK_LINE = 101;
    private static final String MEDIUM_VARIANT = "medium";
    private static final String QUADRUPLE_VARIANT = "quadruple";
    private static final String SMALL_VARIANT = "small";
    private static final String NONUPLE_VARIANT = "nonuple";

    private final PackOutput output;

    public FluidPipeBundleCraftingRecipeProvider(PackOutput output) {
        this.output = output;
    }

    static Map<String, JsonObject> recipes() {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        List<TransportCatalogEntry> quadruples = catalog.entries(TransportKind.FLUID_PIPE);
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (TransportCatalogEntry entry : quadruples) {
            if (!QUADRUPLE_VARIANT.equals(entry.variant())) continue;
            String material = entry.materialId().value().path();
            TransportCatalogEntry medium = catalog
                .find(TransportKind.FLUID_PIPE, entry.materialId(), MEDIUM_VARIANT)
                .orElseThrow(() -> new IllegalStateException("Missing medium fluid pipe for " + material));
            recipes.put("quadruple/" + material, pack(entry, medium, material));
            recipes.put("unpack_quadruple/" + material, unpack(entry, medium, material));
        }
        for (TransportCatalogEntry entry : quadruples) {
            if (!NONUPLE_VARIANT.equals(entry.variant())) continue;
            String material = entry.materialId().value().path();
            TransportCatalogEntry small = catalog
                .find(TransportKind.FLUID_PIPE, entry.materialId(), SMALL_VARIANT)
                .orElseThrow(() -> new IllegalStateException("Missing small fluid pipe for " + material));
            recipes.put("nonuple/" + material, nonuplePack(entry, small, material));
            recipes.put("unpack_nonuple/" + material, nonupleUnpack(entry, small, material));
        }
        return recipes;
    }

    private static JsonObject pack(TransportCatalogEntry quadruple, TransportCatalogEntry medium, String material) {
        JsonObject keyP = new JsonObject();
        keyP.add("ingredient", ingredient(medium.id().toString()));

        JsonObject key = new JsonObject();
        key.add("P", keyP);

        JsonArray pattern = new JsonArray();
        pattern.add("PP");
        pattern.add("PP");

        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.add("pattern", pattern);
        recipe.add("key", key);
        recipe.addProperty("mirrored", false);
        recipe.add("result", result(quadruple.id().toString(), 1));
        recipe.add("source", provenance(quadruple, PACK_LINE, PACK_SYMBOL));
        return recipe;
    }

    private static JsonObject unpack(TransportCatalogEntry quadruple, TransportCatalogEntry medium, String material) {
        JsonArray ingredients = new JsonArray();
        JsonObject wrapper = new JsonObject();
        wrapper.add("ingredient", ingredient(quadruple.id().toString()));
        ingredients.add(wrapper);

        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_shapeless");
        recipe.add("ingredients", ingredients);
        recipe.add("result", result(medium.id().toString(), 4));
        recipe.add("source", provenance(quadruple, UNPACK_LINE, UNPACK_SYMBOL));
        return recipe;
    }

    private static JsonObject nonuplePack(TransportCatalogEntry nonuple, TransportCatalogEntry small, String material) {
        JsonObject keyP = new JsonObject();
        keyP.add("ingredient", ingredient(small.id().toString()));

        JsonObject key = new JsonObject();
        key.add("P", keyP);

        JsonArray pattern = new JsonArray();
        pattern.add("PPP");
        pattern.add("PPP");
        pattern.add("PPP");

        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.add("pattern", pattern);
        recipe.add("key", key);
        recipe.addProperty("mirrored", false);
        recipe.add("result", result(nonuple.id().toString(), 1));
        recipe.add("source", provenance(nonuple, NONUPLE_PACK_LINE, PACK_SYMBOL));
        return recipe;
    }

    private static JsonObject nonupleUnpack(TransportCatalogEntry nonuple, TransportCatalogEntry small, String material) {
        JsonArray ingredients = new JsonArray();
        JsonObject wrapper = new JsonObject();
        wrapper.add("ingredient", ingredient(nonuple.id().toString()));
        ingredients.add(wrapper);

        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_shapeless");
        recipe.add("ingredients", ingredients);
        recipe.add("result", result(small.id().toString(), 9));
        recipe.add("source", provenance(nonuple, NONUPLE_UNPACK_LINE, UNPACK_SYMBOL));
        return recipe;
    }

    private static JsonObject ingredient(String id) {
        JsonObject item = new JsonObject();
        item.addProperty("item", id);
        return item;
    }

    private static JsonObject result(String id, int count) {
        JsonObject result = new JsonObject();
        result.addProperty("id", id);
        result.addProperty("count", count);
        return result;
    }

    private static JsonObject provenance(TransportCatalogEntry entry, int line, String symbol) {
        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + SOURCE_PATH + "#L" + line + "#" + symbol + "@" + SOURCE_HASH);
        source.addProperty("legacyPath", SOURCE_PATH);
        source.addProperty("legacyLines", String.valueOf(line));
        source.addProperty("legacySymbol", symbol);
        return source;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        recipes().forEach((name, recipe) -> writes.add(save(cache, name, recipe)));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> save(CachedOutput cache, String name, JsonObject recipe) {
        return DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
            .resolve("gt6modern/recipe/fluid_pipe_bundle/" + name + ".json"));
    }

    @Override
    public String getName() {
        return "Pinned source bounded fluid pipe bundle crafting recipes";
    }
}
