// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Registered B04 consumer recipe, MultiItemTechnological L161, pinned 3703e403.
 * Uses existing material/form inputs; upstream natural part manufacture remains B02 work. */
public final class VentCoverCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public VentCoverCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static JsonObject recipeJson() {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false); // CR.DEF_REV does not contain MIR.
        JsonArray pattern = new JsonArray();
        List.of("RRR", "RXR", "RRR").forEach(pattern::add);
        recipe.add("pattern", pattern);
        JsonObject keys = new JsonObject();
        keys.add("R", anyIron("stick"));
        keys.add("X", anyIron("rotor"));
        recipe.add("key", keys);
        JsonObject result = new JsonObject();
        result.addProperty("id", "gt6modern:standalone_multi_item_technological_1022");
        result.addProperty("count", 1);
        recipe.add("result", result);
        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/src/main/java/gregtech/items/MultiItemTechnological.java#L161#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", "src/main/java/gregtech/items/MultiItemTechnological.java");
        source.addProperty("legacyLines", "161");
        source.addProperty("legacySymbol", "CR.shaped");
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject anyIron(String form) {
        var catalog = CompleteContentCatalog.loadDefault();
        JsonArray alternatives = new JsonArray();
        RuleMaterialProfiles.members("Iron").stream().map(profile -> profile.materialId()).sorted()
            .filter(material -> catalog.supports(material, form)).forEach(material -> {
                JsonObject ingredient = new JsonObject();
                ingredient.addProperty("type", "neoforge:components");
                ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
                JsonObject components = new JsonObject();
                components.addProperty(MaterialFormKeys.materialIdComponent().toString(), material.toString());
                ingredient.add("components", components);
                alternatives.add(ingredient);
            });
        if (alternatives.isEmpty()) throw new IllegalStateException("Missing pinned ANY.Iron " + form);
        JsonObject binding = new JsonObject(); binding.add("ingredient", alternatives); return binding;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return DataProvider.saveStable(cache, recipeJson(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
            .resolve("gt6modern/recipe/b04/vent_cover/1022.json"));
    }
    @Override public String getName() { return "Pinned Vent1022 cover crafting"; }
}
