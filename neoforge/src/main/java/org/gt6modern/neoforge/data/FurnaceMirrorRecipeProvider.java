// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.recipe.rule.FurnaceMirrorRuleCatalog;

/** Native furnace recipes; NeoForge's component ingredient distinguishes shared form items. */
public final class FurnaceMirrorRecipeProvider implements DataProvider {
    private final PackOutput output;

    public FurnaceMirrorRecipeProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (FurnaceMirrorRuleCatalog.Rule rule : FurnaceMirrorRuleCatalog.all()) {
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "minecraft:smelting");
            recipe.addProperty("category", "misc");
            JsonObject ingredient = new JsonObject();
            ingredient.addProperty("type", "neoforge:components");
            ingredient.addProperty("items", org.gt6modern.core.content.MaterialFormKeys.formItemId(rule.inputForm()).toString());
            JsonObject inputComponents = new JsonObject();
            inputComponents.addProperty("gt6modern:material_id", rule.inputMaterial().toString());
            ingredient.add("components", inputComponents);
            ingredient.addProperty("strict", false);
            recipe.add("ingredient", ingredient);
            JsonObject result = new JsonObject();
            result.addProperty("id", org.gt6modern.core.content.MaterialFormKeys.formItemId(rule.outputForm()).toString());
            result.addProperty("count", rule.outputCount());
            JsonObject outputComponents = new JsonObject();
            outputComponents.addProperty("gt6modern:material_id", rule.outputMaterial().toString());
            result.add("components", outputComponents);
            recipe.add("result", result);
            recipe.addProperty("experience", rule.experience());
            recipe.addProperty("cookingtime", 200);
            Path target = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/furnace_mirror")
                .resolve(rule.inputMaterial().value().path()).resolve(rule.inputForm() + ".json");
            writes.add(DataProvider.saveStable(cache, recipe, target));
        }
        // MultiItemRandomTools:70-74: each independent compound contains U9, not a dust item.
        List<String> compounds = List.of("bronze", "brass", "bismuth_bronze", "arsenic_copper", "arsenic_bronze");
        for (int meta = 0; meta < compounds.size(); meta++) {
            var recipe = new JsonObject();
            recipe.addProperty("type", "minecraft:smelting");
            recipe.addProperty("category", "misc");
            var ingredient = new JsonObject();
            ingredient.addProperty("item", "gt6modern:standalone_multi_item_random_tools_" + meta);
            recipe.add("ingredient", ingredient);
            var result = new JsonObject();
            result.addProperty("id", "gt6modern:form_nugget");
            result.addProperty("count", 1);
            var components = new JsonObject();
            components.addProperty("gt6modern:material_id", "gt6modern:" + compounds.get(meta));
            result.add("components", components);
            recipe.add("result", result);
            recipe.addProperty("experience", 0);
            recipe.addProperty("cookingtime", 200);
            var source = new JsonObject();
            String path = "src/main/java/gregtech/items/MultiItemRandomTools.java";
            String lines = Integer.toString(70 + meta);
            source.addProperty("sourceEntryKey", "source/" + path + "#L" + lines
                + "#RM.add_smelting@3703e40308c8c030763fd6297dea8b210d2a77b1");
            source.addProperty("legacyPath", path);
            source.addProperty("legacyLines", lines);
            source.addProperty("legacySymbol", "RM.add_smelting");
            recipe.add("source", source);
            writes.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/furnace_mirror/compound_" + meta + ".json")));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "GT6 material-component furnace mirrors";
    }
}
