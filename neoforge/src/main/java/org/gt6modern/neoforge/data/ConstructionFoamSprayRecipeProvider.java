// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.ConstructionFoamSprayRecipes;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;

/** Empty spray can from pinned MultiItemRandomTools240, with paid file/saw remainders. */
public final class ConstructionFoamSprayRecipeProvider implements DataProvider {
    private final PackOutput output;
    public ConstructionFoamSprayRecipeProvider(PackOutput output) { this.output = output; }

    static JsonObject recipe() {
        var recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false); // CR.DEF_NCC has no MIR flag.
        var pattern = new JsonArray();
        List.of("Rf", "Cs").forEach(pattern::add);
        recipe.add("pattern", pattern);
        var keys = new JsonObject();
        var redstone = new JsonArray();
        // Exact itemRedstone bindings from LoaderOreDictReRegistrations480-491,
        // as used by the existing handheld tachometer acquisition provider.
        for (String pair : List.of("redstone/ore_raw", "redstone/gem_flawless", "redstone/gem",
                "redstonia/gem", "redstone/dust", "redstonia/dust", "redstone/plate",
                "redstonia/plate", "redstone/plate_gem", "redstonia/plate_gem", "redstone/crystal")) {
            var parts = pair.split("/");
            CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(parts[0]), parts[1], 1)
                .ifPresent(stack -> redstone.add(ingredient(stack)));
        }
        var redstoneBinding = new JsonObject(); redstoneBinding.add("ingredient", redstone);
        keys.add("R", redstoneBinding);
        var plate = new JsonObject();
        plate.add("ingredient", ingredient(CatalogRecipeFormResolver.resolve(
            MaterialId.gt6Modern("tin"), "plate_curved", 1).orElseThrow()));
        keys.add("C", plate);
        keys.add("f", tool("craftingToolFile"));
        keys.add("s", tool("craftingToolSaw"));
        recipe.add("key", keys);
        var result = new JsonObject();
        result.addProperty("id", "gt6modern:standalone_multi_item_random_tools_999");
        result.addProperty("count", 1);
        recipe.add("result", result);
        var source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + ConstructionFoamSprayRecipes.LEGACY_SOURCE
            + "#L240#CR.shaped@" + FormingRuleCatalog.LEGACY_COMMIT);
        source.addProperty("legacyPath", ConstructionFoamSprayRecipes.LEGACY_SOURCE);
        source.addProperty("legacyLines", "240");
        source.addProperty("legacySymbol", "CR.shaped");
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject ingredient(RecipeItemStack stack) {
        var ingredient = new JsonObject();
        if (stack.components().isEmpty()) ingredient.addProperty("item", stack.itemId().toString());
        else {
            ingredient.addProperty("type", "neoforge:components");
            ingredient.addProperty("items", stack.itemId().toString());
            var components = new JsonObject();
            stack.components().forEach((key, value) -> components.add(key.toString(), JsonParser.parseString(value)));
            ingredient.add("components", components);
        }
        return ingredient;
    }
    private static JsonObject tool(String role) {
        var binding = new JsonObject(); binding.addProperty("tool", role); return binding;
    }
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return DataProvider.saveStable(cache, recipe(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
            .resolve("gt6modern/recipe/b04/empty_spray_can.json"));
    }
    @Override public String getName() { return "B04 construction foam empty spray can"; }
}
