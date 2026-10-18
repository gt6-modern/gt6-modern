// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B02ToolManufacturingRecipeProviderTest {
    @Test void generatesExactSourceBackedChainAndStableSecondRun(@TempDir Path root) throws Exception {
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        List<Path> paths;
        try (var files = Files.walk(root)) { paths = files.filter(Files::isRegularFile).sorted().toList(); }
        assertEquals(3, paths.size());
        var before = new java.util.ArrayList<String>();
        for (var path : paths) before.add(Files.readString(path));
        var stone = read(folder, "stone_hardhammer");
        assertEquals(List.of("XX ", "XXS", "XX "), rows(stone));
        assertTrue(stone.get("mirrored").getAsBoolean());
        assertEquals("gt6modern:stone", stone.getAsJsonObject("key").getAsJsonObject("X")
            .getAsJsonObject("ingredient").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertHammer(stone, "stone", 1600);
        var head = read(folder, "iron_hammer_head");
        assertEquals(List.of("II ", "IIh", "II "), rows(head));
        assertFalse(head.get("mirrored").getAsBoolean());
        assertEquals("minecraft:iron_ingot", head.getAsJsonObject("key").getAsJsonObject("I")
            .getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("craftingToolHardHammer", head.getAsJsonObject("key").getAsJsonObject("h").get("tool").getAsString());
        assertEquals("gt6modern:form_tool_head_hammer", head.getAsJsonObject("result").get("id").getAsString());
        assertEquals("gt6modern:iron", head.getAsJsonObject("result").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        var iron = read(folder, "iron_hardhammer");
        assertEquals("gt6modern:source_shapeless", iron.get("type").getAsString());
        var ingredients = iron.getAsJsonArray("ingredients");
        assertEquals(2, ingredients.size());
        var headInput = ingredients.get(0).getAsJsonObject().getAsJsonObject("ingredient");
        assertEquals("gt6modern:form_tool_head_hammer", headInput.get("items").getAsString());
        assertEquals("gt6modern:iron", headInput.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertEquals("minecraft:stick", ingredients.get(1).getAsJsonObject().getAsJsonObject("ingredient").get("item").getAsString());
        assertHammer(iron, "iron", 25600);
        for (var name : List.of("stone_hardhammer", "iron_hammer_head", "iron_hardhammer")) {
            var source = read(folder, name).getAsJsonObject("source");
            assertEquals(4, source.size());
            assertTrue(source.get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for (int i = 0; i < paths.size(); i++) assertEquals(before.get(i), Files.readString(paths.get(i)));
    }
    private static void assertHammer(JsonObject recipe, String material, long maximum) {
        var result = recipe.getAsJsonObject("result");
        assertEquals("gt6modern:standalone_tool_hardhammer", result.get("id").getAsString());
        assertEquals(1, result.get("count").getAsInt());
        var state = result.getAsJsonObject("components").getAsJsonObject("gt6modern:tool_state");
        assertEquals(1, state.get("version").getAsInt());
        assertEquals("gt6modern:" + material, state.get("primary_material").getAsString());
        assertEquals("gt6modern:wood", state.get("secondary_material").getAsString());
        assertEquals(maximum, state.get("maximum_durability").getAsLong());
        for (var field : List.of("damage", "stored_energy", "energy_capacity", "voltage")) assertEquals(0, state.get(field).getAsLong());
        assertEquals("hardhammer", state.get("mode").getAsString());
    }
    private static List<String> rows(JsonObject recipe) {
        return recipe.getAsJsonArray("pattern").asList().stream().map(value -> value.getAsString()).toList();
    }
    private static JsonObject read(Path folder, String name) throws Exception {
        return JsonParser.parseString(Files.readString(folder.resolve(name + ".json"))).getAsJsonObject();
    }
}
