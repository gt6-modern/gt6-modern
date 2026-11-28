// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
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
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Source assemblies, not a claim that upstream tools, parts and lubricant are obtainable. */
public final class B03CustomGearboxRecipeProvider implements DataProvider {
    private static final String SOURCE = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String PIN = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final List<Assembly> ROWS = List.of(
        new Assembly(24779, "brass", 1686, true),
        new Assembly(24789, "arsenic_copper", 1694, true),
        new Assembly(24799, "arsenic_bronze", 1702, true),
        new Assembly(24809, "wood_treated", 1669, true),
        new Assembly(24819, "bronze", 1678, true),
        new Assembly(24829, "ANY.Steel", 1710, false),
        new Assembly(24839, "titanium", 1718, false),
        new Assembly(24849, "tungstensteel", 1726, false),
        new Assembly(24859, "iridium", 1734, false),
        new Assembly(24869, "titanium_iridium", 1742, false),
        new Assembly(24879, "trinitanium", 1750, false),
        new Assembly(24889, "trinaquadalloy", 1758, false),
        new Assembly(24899, "adamantium", 1766, false));
    private final PackOutput output;

    public B03CustomGearboxRecipeProvider(PackOutput output) { this.output = output; }

    public static Map<String, JsonObject> recipes() {
        var catalog = CompleteContentCatalog.loadDefault();
        Map<String, JsonObject> result = new LinkedHashMap<>();
        for (Assembly row : ROWS) {
            boolean wood = row.id() == 24809;
            // #485 / #456: the catalogue shell for these ids is no longer registered, so the
            // axle these recipes produce and consume is the transport lane's block - the one
            // that carries the six connection properties and the axle runtime. Before this the
            // recipe yielded an inert shell while a second, functional axle existed beside it.
            String axle = "gt6modern:transport/rotational_axle/" + (row.id() - 8);
            JsonObject keys = new JsonObject();
            keys.add("A", binding(item(axle)));
            JsonArray oils = new JsonArray();
            oils.add(item("gt6modern:lubricant_bucket"));
            if (row.early()) oils.add(item("gt6modern:seed_oil_bucket"));
            keys.add("L", binding(oils));
            keys.add(wood ? "s" : "w", tool(wood ? "craftingToolSaw" : "craftingToolWrench"));
            keys.add(wood ? "P" : "M", material(catalog, wood ? "plate" : "casing_machine", row.material()));
            result.put("custom_gearbox_" + row.id(), recipe(wood ? List.of("PsP", "ALA", "PAP")
                : List.of("wAL", "AMA"), keys, "gt6modern:machine/gear_box/" + row.id(), row.line()));
            JsonObject axleKeys = new JsonObject();
            axleKeys.add("S", material(catalog, "stick_long", row.material()));
            axleKeys.add("f", tool("craftingToolFile"));
            axleKeys.add(wood ? "r" : "h", tool(wood ? "craftingToolSoftHammer" : "craftingToolHardHammer"));
            result.put("medium_axle_" + (row.id() - 8), recipe(List.of("  S", wood ? " r " : " h ", "S f"),
                axleKeys, axle, row.line() - 5));
        }
        return Collections.unmodifiableMap(result);
    }

    private static JsonObject recipe(List<String> rows, JsonObject keys, String id, int line) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false); // MultiTileEntityRegistry uses DEF_REV_NCC, not MIR.
        JsonArray pattern = new JsonArray(); rows.forEach(pattern::add);
        recipe.add("pattern", pattern);
        recipe.add("key", keys);
        JsonObject result = new JsonObject(); result.addProperty("id", id); result.addProperty("count", 1);
        recipe.add("result", result);
        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + SOURCE + "#L" + line + "#aRegistry.add@" + PIN);
        source.addProperty("legacyPath", SOURCE);
        source.addProperty("legacyLines", Integer.toString(line));
        source.addProperty("legacySymbol", "aRegistry.add");
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject material(CompleteContentCatalog catalog, String form, String material) {
        if (!material.equals("ANY.Steel")) return binding(component(catalog, form, MaterialId.gt6Modern(material)));
        JsonArray alternatives = new JsonArray();
        for (var steel : RuleMaterialProfiles.members("Steel")) {
            if (catalog.supports(steel.materialId(), form)) alternatives.add(component(catalog, form, steel.materialId()));
        }
        if (alternatives.isEmpty()) throw new IllegalStateException("Missing ANY.Steel " + form);
        return binding(alternatives);
    }
    private static JsonObject component(CompleteContentCatalog catalog, String form, MaterialId material) {
        if (!catalog.supports(material, form)) throw new IllegalStateException("Missing gearbox input " + material + "/" + form);
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject(); components.addProperty("gt6modern:material_id", material.toString());
        ingredient.add("components", components);
        return ingredient;
    }
    private static JsonObject item(String id) { JsonObject value = new JsonObject(); value.addProperty("item", id); return value; }
    private static JsonObject binding(JsonElement ingredient) {
        JsonObject value = new JsonObject(); value.add("ingredient", ingredient); return value;
    }
    private static JsonObject tool(String name) { JsonObject value = new JsonObject(); value.addProperty("tool", name); return value; }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(cache,
            entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/" + entry.getKey() + ".json"))).toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned B03 custom gearbox and medium axle assemblies"; }
    private record Assembly(int id, String material, int line, boolean early) { }
}
