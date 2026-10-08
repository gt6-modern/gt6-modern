// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies the exact B01 acquisition recipe shapes and the circuit tag hierarchy.
 */
class B01WorldResourceRecipeProviderTest {

    @Test
    void writesExactlySixFiles(@TempDir Path tempDir) throws IOException {
        Path root = generate(tempDir);
        List<Path> files;
        try (var stream = Files.walk(root)) {
            files = stream.filter(Files::isRegularFile).toList();
        }
        assertEquals(6, files.size(), "B01 provider must emit exactly six files");
    }

    @Test
    void writesToCorrectDataRoot(@TempDir Path tempDir) throws IOException {
        Path root = generate(tempDir);
        assertTrue(Files.exists(root.resolve(
                "data/gt6modern/recipe/b01/prospector.json")),
            "prospector must be under data/gt6modern/recipe/b01/");
        assertTrue(Files.exists(root.resolve(
                "data/gt6modern/recipe/b01/bedrock_drill_controller.json")),
            "controller must be under data/gt6modern/recipe/b01/");
        assertTrue(Files.exists(root.resolve(
                "data/gt6modern/recipe/b01/bedrock_drill_head.json")),
            "head must be under data/gt6modern/recipe/b01/");
    }

    @Test
    void prospectorIsShapelessWithIngredientsArray(@TempDir Path tempDir) throws IOException {
        JsonObject recipe = read(tempDir, "data/gt6modern/recipe/b01/prospector.json");
        assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
        assertFalse(recipe.has("key"), "shapeless recipe must not have key");
        assertFalse(recipe.has("pattern"), "shapeless recipe must not have pattern");
        assertFalse(recipe.has("mirrored"), "shapeless recipe must not have mirrored");
        assertFalse(recipe.has("source"), "shapeless recipe must not have source");
        JsonArray ingredients = recipe.getAsJsonArray("ingredients");
        assertNotNull(ingredients);
        assertEquals(2, ingredients.size(), "prospector must have two ingredients");
        JsonObject hammer = ingredients.get(0).getAsJsonObject();
        assertEquals("neoforge:components", hammer.get("type").getAsString());
        String hammerItem = hammer.get("items").getAsString();
        assertEquals("gt6modern:form_tool_head_hammer", hammerItem);
        assertEquals("gt6modern:iron",
            hammer.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        JsonObject stick = ingredients.get(1).getAsJsonObject();
        assertEquals("minecraft:stick", stick.get("item").getAsString());
        JsonObject result = recipe.getAsJsonObject("result");
        assertEquals("gt6modern:prospector", result.get("id").getAsString());
        assertEquals(1, result.get("count").getAsInt());
    }

    @Test
    void drillControllerPatternAndKeys(@TempDir Path tempDir) throws IOException {
        JsonObject recipe = read(tempDir,
            "data/gt6modern/recipe/b01/bedrock_drill_controller.json");
        assertEquals(List.of("PYP", "CMC", "GIG"), patternOf(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        assertEquals("gt6modern:machine/multiblock_processor/17999",
            recipe.getAsJsonObject("result").get("id").getAsString());
        JsonObject key = recipe.getAsJsonObject("key");
        assertEquals("gt6modern:standalone_multi_item_technological_30502",
            itemOf(key, "P"));
        assertEquals("gt6modern:standalone_multi_item_technological_12045",
            itemOf(key, "Y"));
        assertEquals("gt6modern:circuit6", tagOf(key, "C"));
        assertMaterial(key, "M", "gt6modern:titanium", "casing_machine_dense");
        assertMaterial(key, "G", "gt6modern:tungsten_steel", "gear_gt");
        assertMaterial(key, "I", "gt6modern:tungsten_steel", "tool_head_drill");
    }

    @Test
    void drillHeadHasDiamondAlternatives(@TempDir Path tempDir) throws IOException {
        JsonObject recipe = read(tempDir,
            "data/gt6modern/recipe/b01/bedrock_drill_head.json");
        assertEquals(List.of("DID", "GMG", "DID"), patternOf(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        assertEquals("gt6modern:machine/multiblock_part/18103",
            recipe.getAsJsonObject("result").get("id").getAsString());
        JsonObject key = recipe.getAsJsonObject("key");
        JsonArray alternatives = key.getAsJsonObject("D").getAsJsonArray("ingredient");
        assertEquals(2, alternatives.size(), "D must have exactly two alternatives");
        assertEquals("minecraft:diamond",
            alternatives.get(0).getAsJsonObject().get("item").getAsString());
        JsonObject gem = alternatives.get(1).getAsJsonObject();
        assertEquals("neoforge:components", gem.get("type").getAsString());
        assertEquals("gt6modern:form_gem", gem.get("items").getAsString());
        assertEquals("gt6modern:diamantine",
            gem.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertMaterial(key, "I", "gt6modern:tungsten_steel", "tool_head_drill");
        assertMaterial(key, "G", "gt6modern:tungsten_steel", "gear_gt");
        assertMaterial(key, "M", "gt6modern:tungsten_steel", "casing_machine_dense");
    }

    @Test
    void circuitTagHierarchy(@TempDir Path tempDir) throws IOException {
        JsonObject circuit6 = read(tempDir, "data/gt6modern/tags/item/circuit6.json");
        assertFalse(circuit6.get("replace").getAsBoolean());
        List<String> values6 = valueStrings(circuit6);
        assertTrue(values6.contains("gt6modern:standalone_multi_item_technological_30306"));
        assertTrue(values6.contains("#gt6modern:circuit7"));
        assertEquals(2, values6.size());

        JsonObject circuit7 = read(tempDir, "data/gt6modern/tags/item/circuit7.json");
        assertFalse(circuit7.get("replace").getAsBoolean());
        List<String> values7 = valueStrings(circuit7);
        assertEquals(List.of("#gt6modern:circuit8"), values7);

        JsonObject circuit8 = read(tempDir, "data/gt6modern/tags/item/circuit8.json");
        assertFalse(circuit8.get("replace").getAsBoolean());
        assertEquals(0, circuit8.getAsJsonArray("values").size());
    }

    private static List<String> patternOf(JsonObject recipe) {
        JsonArray array = recipe.getAsJsonArray("pattern");
        return java.util.stream.StreamSupport.stream(array.spliterator(), false)
            .map(element -> element.getAsString())
            .toList();
    }

    private static String itemOf(JsonObject key, String symbol) {
        return key.getAsJsonObject(symbol).getAsJsonObject("ingredient")
            .get("item").getAsString();
    }

    private static String tagOf(JsonObject key, String symbol) {
        return key.getAsJsonObject(symbol).getAsJsonObject("ingredient")
            .get("tag").getAsString();
    }

    private static void assertMaterial(JsonObject key, String symbol, String material,
        String formPath) {
        JsonObject ingredient = key.getAsJsonObject(symbol).getAsJsonObject("ingredient");
        assertEquals("neoforge:components", ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_" + formPath, ingredient.get("items").getAsString());
        assertEquals(material,
            ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }

    private static List<String> valueStrings(JsonObject tag) {
        JsonArray array = tag.getAsJsonArray("values");
        return java.util.stream.StreamSupport.stream(array.spliterator(), false)
            .map(element -> element.getAsString())
            .toList();
    }

    private static JsonObject read(Path tempDir, String relativePath) throws IOException {
        Path root = generate(tempDir);
        Path file = root.resolve(relativePath);
        assertTrue(Files.exists(file), "missing generated file: " + relativePath);
        String content = Files.readString(file);
        assertNotNull(content);
        return JsonParser.parseString(content).getAsJsonObject();
    }

    private static Path generate(Path tempDir) throws IOException {
        PackOutput output = new PackOutput(tempDir);
        B01WorldResourceRecipeProvider provider =
            new B01WorldResourceRecipeProvider(output);
        provider.run(CachedOutput.NO_CACHE).join();
        return tempDir;
    }
}
