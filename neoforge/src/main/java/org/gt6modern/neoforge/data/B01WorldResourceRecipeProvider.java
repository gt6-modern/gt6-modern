// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;

/**
 * B01: minimal acquisition recipes for the B01 world-resource tier.
 *
 * <p>Legacy pins: {@code src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java}
 * lines 1283 (bedrock drill controller) and 1178 (bedrock drill head) at
 * commit 3703e40308c8c030763fd6297dea8b210d2a77b1. The prospector recipe is an
 * owner-approved modern acquisition shim and deliberately does not carry
 * durability/quality overrides.</p>
 */
public final class B01WorldResourceRecipeProvider implements DataProvider {
    private static final String LOADER_PATH =
        "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String LEGACY_COMMIT = "3703e40308c8c030763fd6297dea8b210d2a77b1";

    private final PackOutput output;

    public B01WorldResourceRecipeProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        // Owner-approved modern acquisition: hammer head + stick -> prospector.
        JsonObject prospector = shapelessProspector();

        // L1283: "PYP", "CMC", "GIG" — bedrock drill controller.
        JsonObject drillController = shaped(1283,
                List.of("PYP", "CMC", "GIG"))
            .add("P", itemBinding("gt6modern:standalone_multi_item_technological_30502"))
            .add("Y", itemBinding("gt6modern:standalone_multi_item_technological_12045"))
            .add("C", tagBinding("gt6modern:circuit6"))
            .add("M", materialBinding(MaterialId.gt6Modern("titanium"), "casing_machine_dense"))
            .add("G", materialBinding(MaterialId.gt6Modern("tungsten_steel"), "gear_gt"))
            .add("I", materialBinding(MaterialId.gt6Modern("tungsten_steel"), "tool_head_drill"))
            .build("gt6modern:machine/multiblock_processor/17999", 1);

        // L1178: "DID", "GMG", "DID" — bedrock drill head.
        JsonObject drillHead = shaped(1178,
                List.of("DID", "GMG", "DID"))
            .addAlternative("D", List.of(
                materialBinding(MaterialId.gt6Modern("diamond"), "gem"),
                materialBinding(MaterialId.gt6Modern("diamantine"), "gem")))
            .add("I", materialBinding(MaterialId.gt6Modern("tungsten_steel"), "tool_head_drill"))
            .add("G", materialBinding(MaterialId.gt6Modern("tungsten_steel"), "gear_gt"))
            .add("M", materialBinding(MaterialId.gt6Modern("tungsten_steel"), "casing_machine_dense"))
            .build("gt6modern:machine/multiblock_part/18103", 1);

        List<CompletableFuture<?>> writes = List.of(
            save(cache, "gt6modern/recipe/b01/prospector.json", prospector),
            save(cache, "gt6modern/recipe/b01/bedrock_drill_controller.json", drillController),
            save(cache, "gt6modern/recipe/b01/bedrock_drill_head.json", drillHead),
            saveTag(cache, "circuit6", List.of(
                "gt6modern:standalone_multi_item_technological_30306",
                "#gt6modern:circuit7")),
            saveTag(cache, "circuit7", List.of("#gt6modern:circuit8")),
            saveTag(cache, "circuit8", List.of()));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private JsonObject shapelessProspector() {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:crafting_shapeless");
        var ingredients = new JsonArray();
        ingredients.add(materialBinding(
            MaterialId.gt6Modern("iron"), "tool_head_hammer").getAsJsonObject("ingredient"));
        ingredients.add(itemBinding("minecraft:stick").getAsJsonObject("ingredient"));
        recipe.add("ingredients", ingredients);
        var result = new JsonObject();
        result.addProperty("id", "gt6modern:prospector");
        result.addProperty("count", 1);
        recipe.add("result", result);
        return recipe;
    }

    private record RecipeBuilder(int line, List<String> pattern,
        java.util.SortedMap<String, JsonObject> keys) {

        private RecipeBuilder add(String key, JsonObject binding) {
            keys.put(key, binding);
            return this;
        }

        private RecipeBuilder addAlternative(String key, List<JsonObject> alternatives) {
            var array = new JsonArray();
            alternatives.forEach(alternative -> array.add(alternative.get("ingredient")));
            var binding = new JsonObject();
            binding.add("ingredient", array);
            keys.put(key, binding);
            return this;
        }

        private JsonObject build(String resultId, int count) {
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            var rows = new JsonArray();
            pattern.forEach(rows::add);
            recipe.add("pattern", rows);
            recipe.addProperty("mirrored", false);
            var keyObject = new JsonObject();
            keys.forEach(keyObject::add);
            recipe.add("key", keyObject);
            var result = new JsonObject();
            result.addProperty("id", resultId);
            result.addProperty("count", count);
            recipe.add("result", result);
            var source = new JsonObject();
            source.addProperty("sourceEntryKey", "source/" + LOADER_PATH + "#L" + line
                + "#aRegistry.add@" + LEGACY_COMMIT);
            source.addProperty("legacyPath", LOADER_PATH);
            source.addProperty("legacyLines", Integer.toString(line));
            source.addProperty("legacySymbol", "aRegistry.add");
            recipe.add("source", source);
            return recipe;
        }
    }

    private static RecipeBuilder shaped(int line, List<String> pattern) {
        return new RecipeBuilder(line, pattern, new java.util.TreeMap<>());
    }

    private CompletableFuture<?> save(CachedOutput cache, String path, JsonObject recipe) {
        return DataProvider.saveStable(cache, recipe,
            output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve(path));
    }

    private CompletableFuture<?> saveTag(CachedOutput cache, String name, List<String> values) {
        JsonObject tag = new JsonObject();
        tag.addProperty("replace", false);
        var array = new JsonArray();
        values.forEach(array::add);
        tag.add("values", array);
        return DataProvider.saveStable(cache, tag,
            output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/tags/item/" + name + ".json"));
    }

    private static JsonObject ingredient(JsonObject value) {
        var binding = new JsonObject();
        binding.add("ingredient", value);
        return binding;
    }

    private static JsonObject materialBinding(MaterialId materialId, String formPath) {
        var vanilla = CatalogMaterialBindings.vanillaItem(materialId, formPath);
        if (vanilla.isPresent()) {
            return itemBinding(vanilla.get().toString());
        }
        var value = new JsonObject();
        value.addProperty("type", "neoforge:components");
        value.addProperty("items", MaterialFormKeys.formItemId(formPath).toString());
        var components = new JsonObject();
        components.addProperty(MaterialFormKeys.materialIdComponent().toString(),
            materialId.toString());
        value.add("components", components);
        return ingredient(value);
    }

    private static JsonObject itemBinding(String itemId) {
        var value = new JsonObject();
        value.addProperty("item", itemId);
        return ingredient(value);
    }

    private static JsonObject tagBinding(String tagId) {
        var value = new JsonObject();
        value.addProperty("tag", tagId);
        return ingredient(value);
    }

    @Override
    public String getName() {
        return "B01 world resource recipes";
    }
}
