// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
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

/** The fifteen pinned turbine assemblies; upstream part and tool manufacture belongs to B02. */
public final class B03SteamTurbineRecipeProvider implements DataProvider {
    private static final String SOURCE_PATH = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String SOURCE_HASH = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final List<Assembly> ASSEMBLIES = List.of(
        new Assembly(1512, "bronze", "bronze", 794),
        new Assembly(1515, "bronze", "brass", 795),
        new Assembly(1518, "bronze", "invar", 796),
        new Assembly(1522, "ANY.Steel", "ANY.Steel", 798),
        new Assembly(1525, "ANY.Steel", "chromium", 799),
        new Assembly(1527, "ANY.Steel", "ironwood", 800),
        new Assembly(1528, "ANY.Steel", "steeleaf", 801),
        new Assembly(1529, "ANY.Steel", "thaumium", 802),
        new Assembly(1530, "titanium", "titanium", 804),
        new Assembly(1531, "titanium", "fiery_steel", 805),
        new Assembly(1535, "titanium", "aluminium", 806),
        new Assembly(1538, "titanium", "magnalium", 807),
        new Assembly(1540, "tungstensteel", "void_metal", 809),
        new Assembly(1545, "tungstensteel", "trinitanium", 810),
        new Assembly(1548, "tungstensteel", "graphene", 811));

    private final PackOutput output;

    public B03SteamTurbineRecipeProvider(PackOutput output) {
        this.output = output;
    }

    static Map<String, JsonObject> recipes() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (Assembly assembly : ASSEMBLIES) {
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            // MultiTileEntityRegistry.add uses CR.DEF_REV_NCC, without MIR.
            recipe.addProperty("mirrored", false);
            JsonArray pattern = new JsonArray();
            List.of("TwT", "GSG", "TMT").forEach(pattern::add);
            recipe.add("pattern", pattern);
            JsonObject key = new JsonObject();
            key.add("T", materialInput(catalog, "rotor", assembly.rotor()));
            key.add("S", materialInput(catalog, "stick_long", assembly.chassis()));
            key.add("G", materialInput(catalog, "gear_gt", assembly.chassis()));
            key.add("M", materialInput(catalog, "casing_machine_double", assembly.chassis()));
            JsonObject wrench = new JsonObject();
            wrench.addProperty("tool", "craftingToolWrench");
            key.add("w", wrench);
            recipe.add("key", key);
            JsonObject result = new JsonObject();
            result.addProperty("id", "gt6modern:machine/energy_converter/" + assembly.id());
            result.addProperty("count", 1);
            recipe.add("result", result);
            JsonObject source = new JsonObject();
            source.addProperty("sourceEntryKey", "source/" + SOURCE_PATH + "#L" + assembly.line()
                + "#aRegistry.add@" + SOURCE_HASH);
            source.addProperty("legacyPath", SOURCE_PATH);
            source.addProperty("legacyLines", Integer.toString(assembly.line()));
            source.addProperty("legacySymbol", "aRegistry.add");
            recipe.add("source", source);
            recipes.put("steam_turbine_" + assembly.id(), recipe);
        }
        return Collections.unmodifiableMap(recipes);
    }

    private static JsonObject materialInput(CompleteContentCatalog catalog, String form, String material) {
        JsonObject binding = new JsonObject();
        if ("ANY.Steel".equals(material)) {
            JsonArray alternatives = new JsonArray();
            for (var profile : RuleMaterialProfiles.members("Steel")) {
                if (catalog.supports(profile.materialId(), form)) {
                    alternatives.add(materialIngredient(catalog, form, profile.materialId()));
                }
            }
            if (alternatives.isEmpty()) throw new IllegalStateException("Missing ANY.Steel " + form);
            binding.add("ingredient", alternatives);
        } else {
            binding.add("ingredient", materialIngredient(catalog, form, MaterialId.gt6Modern(material)));
        }
        return binding;
    }

    private static JsonObject materialIngredient(CompleteContentCatalog catalog, String form, MaterialId material) {
        if (!catalog.supports(material, form)) {
            throw new IllegalStateException("Missing turbine ingredient " + material + "/" + form);
        }
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject();
        components.addProperty("gt6modern:material_id", material.toString());
        ingredient.add("components", components);
        return ingredient;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(
            cache, entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/" + entry.getKey() + ".json")
        )).toArray(CompletableFuture[]::new));
    }

    @Override public String getName() { return "Pinned B03 steam turbine crafting recipes"; }

    private record Assembly(int id, String chassis, String rotor, int line) { }
}
