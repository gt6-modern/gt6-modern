// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.transport.CompleteTransportCatalog;

/** Pinned advanced inputs for B01; these recipes do not assert acquisition of their raw inputs. */
public final class B02AdvancedManufacturingRecipeProvider implements DataProvider {
    private static final String TECHNOLOGICAL = "src/main/java/gregtech/items/MultiItemTechnological.java";
    private static final String TOOLS = "src/main/java/gregtech/loaders/a/Loader_Tools.java";
    private static final String PIN = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private final PackOutput output;

    public B02AdvancedManufacturingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        var recipes = new LinkedHashMap<String, JsonObject>();
        var empty = shaped(TECHNOLOGICAL, 385, List.of("CWM", "WGx", "MTd"), technological(11000));
        var keys = empty.getAsJsonObject("key");
        keys.add("C", binding(tag("gt6modern:circuit2")));
        keys.add("W", binding(conductors(28366, 28416)));
        keys.add("M", binding(material("silver", "plate")));
        keys.add("G", binding(tag("c:glass_blocks/colorless")));
        keys.add("T", binding(material("stainless_steel", "screw")));
        keys.add("x", tool("craftingToolWireCutter"));
        keys.add("d", tool("craftingToolScrewdriver"));
        recipes.put("empty_gas_laser", empty);

        var motor = shaped(TECHNOLOGICAL, 412, List.of("CWR", "WIW", "PWC"), technological(12005));
        keys = motor.getAsJsonObject("key");
        keys.add("C", binding(conductors(29266)));
        keys.add("W", binding(resolvedMaterial("annealed_copper", "wire_gt05")));
        keys.add("I", binding(material("neodymium_magnetic", "stick")));
        keys.add("P", binding(material("titanium", "plate_curved")));
        keys.add("R", binding(material("titanium", "stick")));
        recipes.put("tier5_motor", motor);

        var socket = shaped(TECHNOLOGICAL, 765, List.of("CLC", "LBL", "CLC"), technological(30500));
        keys = socket.getAsJsonObject("key");
        keys.add("C", binding(tag("gt6modern:circuit6")));
        keys.add("L", binding(item(technological(11006))));
        keys.add("B", binding(item(technological(30006))));
        recipes.put("crystal_processor_socket", socket);

        // OreProcessing_Tool emits both head patterns without mirroring (DEF_NCC).
        for (boolean gem : List.of(false, true)) {
            var drill = shaped(TOOLS, 309, gem ? List.of("CVC", "CVC", "VhV")
                : List.of("PVP", "PVP", "VhV"), "gt6modern:form_tool_head_drill");
            keys = drill.getAsJsonObject("key");
            keys.add(gem ? "C" : "P", binding(material("tungstensteel", gem ? "plate_gem" : "plate")));
            var steel = new JsonArray();
            for (var profile : RuleMaterialProfiles.members("Steel")) {
                if (CatalogRecipeFormResolver.resolve(profile.materialId(), "plate_curved", 1).isPresent())
                    steel.add(material(profile.materialId().value().path(), "plate_curved"));
            }
            keys.add("V", binding(steel));
            keys.add("h", tool("craftingToolHardHammer"));
            var components = new JsonObject();
            components.addProperty("gt6modern:material_id", "gt6modern:tungstensteel");
            drill.getAsJsonObject("result").add("components", components);
            recipes.put("tungstensteel_drill_tip_" + (gem ? "gem_plate" : "plate"), drill);
        }
        var tiers = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
        var magnetic = List.of("iron_magnetic", "steel_magnetic", "steel_magnetic", "neodymium_magnetic");
        int[][] cables = {{28066}, {28366, 28416}, {28716}, {29016}};
        int[][] wires = {{28350, 28400}, {28351, 28401}, {28352, 28402}, {28403}};
        for (int tier = 0; tier < 4; tier++) {
            var sources = tier == 0 ? List.of("iron_magnetic", "steel_magnetic") : List.of(magnetic.get(tier));
            for (int variant = 0; variant < sources.size(); variant++) {
                var compact = shaped(TECHNOLOGICAL, tier == 0 ? 407 + variant : 408 + tier,
                    List.of("CWR", "WIW", "PWC"), technological(12001 + tier));
                keys = compact.getAsJsonObject("key");
                keys.add("C", binding(conductors(cables[tier])));
                keys.add("W", binding(conductors(wires[tier])));
                keys.add("I", binding(material(sources.get(variant), "stick")));
                keys.add("P", binding(material(tiers.get(tier), "plate_curved")));
                keys.add("R", binding(material(tiers.get(tier), "stick")));
                recipes.put("tier" + (tier + 1) + "_motor" + (tier == 0 ? "_" + sources.get(variant) : ""), compact);
            }
        }
        for (int tier = 0; tier < tiers.size(); tier++) {
            String material = tiers.get(tier);
            var piston = shaped(TECHNOLOGICAL, 421, List.of("TPP", "dSS", "TMG"), technological(12061 + tier));
            keys = piston.getAsJsonObject("key");
            keys.add("T", binding(material(material, "screw")));
            keys.add("P", binding(material(material, "plate")));
            keys.add("d", tool("craftingToolScrewdriver"));
            keys.add("S", binding(material(material, "stick")));
            keys.add("M", binding(item(technological(12001 + tier))));
            keys.add("G", binding(material(material, "gear_gt_small")));
            recipes.put("tier" + (tier + 1) + "_piston", piston);
        }
        return Map.copyOf(recipes);
    }

    private static JsonObject shaped(String path, int line, List<String> rows, String resultId) {
        var recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false);
        var pattern = new JsonArray(); rows.forEach(pattern::add); recipe.add("pattern", pattern);
        recipe.add("key", new JsonObject());
        var result = new JsonObject(); result.addProperty("id", resultId); result.addProperty("count", 1);
        recipe.add("result", result);
        String symbol = path.equals(TOOLS) ? "OreProcessing_Tool" : "CR.shaped";
        var source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + path + "#L" + line + "#" + symbol + "@" + PIN);
        source.addProperty("legacyPath", path); source.addProperty("legacyLines", Integer.toString(line));
        source.addProperty("legacySymbol", symbol); recipe.add("source", source);
        return recipe;
    }

    private static JsonObject resolvedMaterial(String material, String form) {
        var stack = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, 1).orElseThrow();
        return stack.components().isEmpty() ? item(stack.itemId().toString()) : material(material, form);
    }
    private static JsonArray conductors(int... ids) {
        var choices = new JsonArray();
        for (int id : ids) choices.add(item(CompleteTransportCatalog.loadDefault().byLegacyId(id).orElseThrow().id().toString()));
        return choices;
    }
    private static JsonObject material(String material, String form) {
        var ingredient = new JsonObject(); ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", "gt6modern:form_" + form);
        var components = new JsonObject(); components.addProperty("gt6modern:material_id", "gt6modern:" + material);
        ingredient.add("components", components); return ingredient;
    }
    private static JsonObject item(String id) { var value = new JsonObject(); value.addProperty("item", id); return value; }
    private static JsonObject tag(String id) { var value = new JsonObject(); value.addProperty("tag", id); return value; }
    private static JsonObject binding(JsonElement value) { var binding = new JsonObject(); binding.add("ingredient", value); return binding; }
    private static JsonObject tool(String id) { var value = new JsonObject(); value.addProperty("tool", id); return value; }
    private static String technological(int meta) { return "gt6modern:standalone_multi_item_technological_" + meta; }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(cache,
            entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b02/advanced/" + entry.getKey() + ".json"))).toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "B02 source-backed advanced manufacturing"; }
}
