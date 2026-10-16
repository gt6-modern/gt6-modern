// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.attachment.PumpCoverProfile;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;

/** Pinned MultiItemTechnological L419. Motor manufacture and natural inputs remain B02. */
public final class PumpCoverCraftingRecipeProvider implements DataProvider {
    private static final String SOURCE_PATH = "src/main/java/gregtech/items/MultiItemTechnological.java";
    // MT.DATA.Electric_T L3691. MT.Os is the registered elemental osmium identity.
    private static final List<String> MATERIALS = List.of(
        "tin_alloy", "steel_galvanized", "aluminium", "stainless_steel", "chromium",
        "titanium", "iridium", "osmium_elemental", "trinitanium", "trinaquadalloy");
    private final PackOutput output;

    public PumpCoverCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        var catalog = CompleteContentCatalog.loadDefault();
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (var profile : PumpCoverProfile.all()) {
            String material = MATERIALS.get(profile.tier());
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            // CR.DEF_REV = DEF | REV, not MIR. REV is smelting/pulverising recovery metadata.
            recipe.addProperty("mirrored", false);
            JsonArray rows = new JsonArray();
            List.of("TXO", "dPw", "OMT").forEach(rows::add);
            recipe.add("pattern", rows);
            JsonObject keys = new JsonObject();
            keys.add("T", material(catalog, "screw", material));
            keys.add("X", material(catalog, "rotor", material));
            keys.add("P", material(catalog, "plate_curved", material));
            // ANY.Rubber L144 has exactly MT.Rubber; no plastic or generic ring substitute.
            keys.add("O", material(catalog, "ring", "rubber"));
            keys.add("M", item("gt6modern:standalone_multi_item_technological_" + (12000 + profile.tier())));
            keys.add("d", tool("craftingToolScrewdriver"));
            keys.add("w", tool("craftingToolWrench"));
            recipe.add("key", keys);
            JsonObject result = new JsonObject();
            result.addProperty("id", profile.itemId().toString());
            result.addProperty("count", 1);
            recipe.add("result", result);
            JsonObject source = new JsonObject();
            source.addProperty("sourceEntryKey", "source/" + SOURCE_PATH
                + "#L419#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1");
            source.addProperty("legacyPath", SOURCE_PATH);
            source.addProperty("legacyLines", "419");
            source.addProperty("legacySymbol", "CR.shaped");
            recipe.add("source", source);
            recipes.put(Integer.toString(profile.legacyMeta()), recipe);
        }
        return Map.copyOf(recipes);
    }

    private static JsonObject material(CompleteContentCatalog catalog, String form, String material) {
        MaterialId id = MaterialId.gt6Modern(material);
        if (!catalog.supports(id, form)) throw new IllegalStateException("Missing actual " + id + "/" + form);
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject();
        components.addProperty("gt6modern:material_id", id.toString());
        ingredient.add("components", components);
        JsonObject binding = new JsonObject();
        binding.add("ingredient", ingredient);
        return binding;
    }

    private static JsonObject item(String id) {
        JsonObject ingredient = new JsonObject(); ingredient.addProperty("item", id);
        JsonObject binding = new JsonObject(); binding.add("ingredient", ingredient); return binding;
    }
    private static JsonObject tool(String name) {
        JsonObject binding = new JsonObject(); binding.addProperty("tool", name); return binding;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(cache,
            entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/pump_cover/" + entry.getKey() + ".json")))
            .toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned ten-tier Pump cover acquisition"; }
}
