// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/**
 * P12-G08 S2: crafting recipes for the bee machines, pinned to the legacy
 * {@code Loader_MultiTileEntities} rows of the three machine bodies.
 *
 * <p>Ingredient mapping deviations (unported legacy content, see the S1 audit):</p>
 * <ul>
 *   <li>{@code OD.beeCombCrossbred} is a PHASE_13 (Forestry) oredict — substituted with
 *       the GT6-native military comb ({@code gt6modern:comb_military}).</li>
 *   <li>{@code OD.container1000honey} (the 1000 L honey container) is not ported —
 *       substituted with {@code minecraft:honey_bottle}.</li>
 *   <li>Bumblelyzer tier ingredients: the circuit oredict and the emitter/sensor/cable
 *       tier lanes are not ported. Tier 1 is the only craftable tier and uses
 *       {@code wire_fine}/copper (legacy tier-1 copper cable), a red alloy plate
 *       (circuit stand-in), an industrial diamond gem (processor crystal stand-in) and
 *       stainless steel plate/rotor (emitter/sensor stand-ins). Tiers 2-5 remain
 *       creative-only until the circuit lane lands.</li>
 * </ul>
 */
public final class BeeMachineCraftingRecipeProvider implements DataProvider {
    private static final String LOADER_PATH = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";

    private final PackOutput output;

    public BeeMachineCraftingRecipeProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        // L2222: "PPP", "PBP", "TdT" — plate(WoodTreated), bumble hive, screw(ANY.Iron),
        // screwdriver tool. Fully faithful.
        JsonObject bumbliary = shaped("bumbliary", "bumbliary", 2222, List.of("PPP", "PBP", "TdT"))
            .add("P", material("plate", "wood_treated"))
            .add("B", item("gt6modern:bumble_hive"))
            .add("T", material("screw", "iron"))
            .add("d", tool("craftingToolScrewdriver"))
            .build();

        // L2223: "PRP", "HBH", "PCP" — plate(StainlessSteel), basic Bumbliary, chest,
        // crossbred comb (PHASE_13 → military comb), 1000 L honey container → bottle.
        JsonObject advanced = shaped("bumbliary_advanced", "bumbliary_advanced", 2223,
                List.of("PRP", "HBH", "PCP"))
            .add("P", material("plate", "stainless_steel"))
            .add("R", item("gt6modern:comb_military"))
            .add("H", item("minecraft:honey_bottle"))
            .add("B", item("gt6modern:bumbliary"))
            .add("C", item("minecraft:chest"))
            .build();

        // L1608: "WXW", "ZMP", "CYC" — tier-1 Bumblelyzer with the documented stand-ins.
        JsonObject bumblelyzer = shaped("bumblelyzer", "bumblelyzer", 1608,
                List.of("WXW", "ZMP", "CYC"))
            .add("W", material("wire_fine", "copper"))
            .add("X", material("plate", "stainless_steel"))
            .add("Z", item("minecraft:honey_bottle"))
            .add("M", material("casing_machine", "stainless_steel"))
            .add("P", material("gem", "diamond_industrial"))
            .add("C", material("plate", "red_alloy"))
            .add("Y", material("rotor", "stainless_steel"))
            .build();

        List<CompletableFuture<?>> writes = List.of(
            save(cache, "bumbliary", bumbliary),
            save(cache, "bumbliary_advanced", advanced),
            save(cache, "bumblelyzer", bumblelyzer));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private record RecipeBuilder(String resultId, int line, List<String> pattern,
        java.util.SortedMap<String, JsonObject> keys) {
        private RecipeBuilder add(String key, JsonObject binding) {
            keys.put(key, binding);
            return this;
        }

        private JsonObject build() {
            JsonObject recipe = new JsonObject();
            recipe.addProperty("type", "gt6modern:source_crafting");
            var rows = new com.google.gson.JsonArray();
            pattern.forEach(rows::add);
            recipe.add("pattern", rows);
            recipe.addProperty("mirrored", false);
            var keyObject = new JsonObject();
            keys.forEach(keyObject::add);
            recipe.add("key", keyObject);
            var result = new JsonObject();
            result.addProperty("id", resultId);
            result.addProperty("count", 1);
            recipe.add("result", result);
            var source = new JsonObject();
            source.addProperty("sourceEntryKey", "source/" + LOADER_PATH + "#L" + line
                + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1");
            source.addProperty("legacyPath", LOADER_PATH);
            source.addProperty("legacyLines", Integer.toString(line));
            source.addProperty("legacySymbol", "aRegistry.add");
            recipe.add("source", source);
            return recipe;
        }
    }

    private static RecipeBuilder shaped(String resultId, String name, int line,
        List<String> pattern) {
        return new RecipeBuilder("gt6modern:" + resultId, line, pattern,
            new java.util.TreeMap<>());
    }

    private CompletableFuture<?> save(CachedOutput cache, String name, JsonObject recipe) {
        return DataProvider.saveStable(cache, recipe, output.getOutputFolder(
                PackOutput.Target.DATA_PACK)
            .resolve("gt6modern/recipe/bee/" + name + ".json"));
    }

    private static JsonObject ingredient(JsonObject value) {
        var binding = new JsonObject();
        binding.add("ingredient", value);
        return binding;
    }

    private static JsonObject material(String form, String material) {
        var value = new JsonObject();
        value.addProperty("type", "neoforge:components");
        value.addProperty("items", org.gt6modern.core.content.MaterialFormKeys.formItemId(form).toString());
        var components = new JsonObject();
        components.addProperty("gt6modern:material_id", "gt6modern:" + material);
        value.add("components", components);
        return ingredient(value);
    }

    private static JsonObject item(String itemId) {
        var value = new JsonObject();
        value.addProperty("item", itemId);
        return ingredient(value);
    }

    private static JsonObject tool(String name) {
        var binding = new JsonObject();
        binding.addProperty("tool", name);
        return binding;
    }

    @Override
    public String getName() {
        return "P12-G08 S2 bee machine crafting recipes";
    }
}
