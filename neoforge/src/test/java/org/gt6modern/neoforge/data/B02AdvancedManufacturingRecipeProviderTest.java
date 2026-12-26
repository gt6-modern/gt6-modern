// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B02AdvancedManufacturingRecipeProviderTest {
    @Test void preservesSourcePatternsToolsAndMaterialIdentity() {
        var recipes = B02AdvancedManufacturingRecipeProvider.recipes();
        assertEquals(15, recipes.size());
        var empty = recipes.get("empty_gas_laser");
        assertPattern(empty, "CWM", "WGx", "MTd");
        assertEquals("craftingToolWireCutter", empty.getAsJsonObject("key").getAsJsonObject("x").get("tool").getAsString());
        assertEquals("craftingToolScrewdriver", empty.getAsJsonObject("key").getAsJsonObject("d").get("tool").getAsString());
        assertEquals("gt6modern:circuit2", ingredient(empty, "C").get("tag").getAsString());
        assertEquals(2, empty.getAsJsonObject("key").getAsJsonObject("W").getAsJsonArray("ingredient").size());
        assertEquals("c:glass_blocks/colorless", ingredient(empty, "G").get("tag").getAsString());
        assertEquals("gt6modern:stainless_steel", ingredient(empty, "T").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        var motor = recipes.get("tier5_motor");
        assertPattern(motor, "CWR", "WIW", "PWC");
        assertTrue(ingredient(motor, "W").has("item"), "5x annealed copper must resolve to the real transport wire");
        assertEquals("gt6modern:neodymium_magnetic", ingredient(motor, "I").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        var socket = recipes.get("crystal_processor_socket");
        assertPattern(socket, "CLC", "LBL", "CLC");
        assertEquals("gt6modern:circuit6", ingredient(socket, "C").get("tag").getAsString());
        assertEquals("gt6modern:standalone_multi_item_technological_11006", ingredient(socket, "L").get("item").getAsString());
        for (boolean gem : List.of(false, true)) {
            var drill = recipes.get("tungstensteel_drill_tip_" + (gem ? "gem_plate" : "plate"));
            assertPattern(drill, gem ? "CVC" : "PVP", gem ? "CVC" : "PVP", "VhV");
            assertEquals("craftingToolHardHammer", drill.getAsJsonObject("key").getAsJsonObject("h").get("tool").getAsString());
            assertEquals("gt6modern:form_" + (gem ? "plate_gem" : "plate"), ingredient(drill, gem ? "C" : "P").get("items").getAsString());
            assertEquals("gt6modern:tungstensteel", drill.getAsJsonObject("result").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            assertFalse(drill.getAsJsonObject("key").getAsJsonObject("V").getAsJsonArray("ingredient").isEmpty());
        }
        recipes.values().forEach(recipe -> {
            assertFalse(recipe.get("mirrored").getAsBoolean());
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
            assertTrue(recipe.getAsJsonObject("source").get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        });
    }
    @Test void writesExactlyFiveStableRecipes(@TempDir Path root) throws Exception {
        var provider = new B02AdvancedManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        List<Path> paths;
        try (var stream = Files.walk(root)) { paths = stream.filter(Files::isRegularFile).sorted().toList(); }
        assertEquals(15, paths.size());
        var first = new java.util.ArrayList<String>();
        for (var path : paths) first.add(Files.readString(path));
        provider.run(CachedOutput.NO_CACHE).join();
        for (int i = 0; i < paths.size(); i++) assertEquals(first.get(i), Files.readString(paths.get(i)));
    }
    private static JsonObject ingredient(JsonObject recipe, String key) {
        return recipe.getAsJsonObject("key").getAsJsonObject(key).getAsJsonObject("ingredient");
    }
    private static void assertPattern(JsonObject recipe, String... rows) {
        assertEquals(List.of(rows), recipe.getAsJsonArray("pattern").asList().stream().map(v -> v.getAsString()).toList());
    }
}
