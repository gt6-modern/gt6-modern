// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.crafting.Ingredient;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TachometerCraftingRecipeProviderTest {
    @Test void exactSourceRowsCostsAndFreshStackReset() throws Exception {
        var recipes = TachometerCraftingRecipeProvider.recipes();
        assertEquals(Set.of("tachometer", "tachometer_reset"), recipes.keySet());
        var assembly = recipes.get("tachometer");
        assertEquals("gt6modern:source_crafting", assembly.get("type").getAsString());
        assertFalse(assembly.get("mirrored").getAsBoolean());
        var rows = assembly.getAsJsonArray("pattern").asList().stream().map(e -> e.getAsString()).toList();
        assertEquals(List.of("WGW", "YXY", "WPW"), rows);
        for (var entry : java.util.Map.of('W', 4, 'G', 1, 'Y', 2, 'P', 1, 'X', 1).entrySet())
            assertEquals(entry.getValue().longValue(), rows.stream().flatMapToInt(String::chars).filter(c -> c == entry.getKey()).count());
        var key = assembly.getAsJsonObject("key");
        assertEquals(Set.of("W", "G", "Y", "P", "X"), key.keySet());
        assertEquals("c:glass_blocks/colorless", ingredient(key, "G").get("tag").getAsString());
        assertEquals(TachometerCraftingRecipeProvider.HANDHELD, ingredient(key, "X").get("item").getAsString());
        assertFalse(key.getAsJsonObject("X").has("tool"));
        var reset = recipes.get("tachometer_reset");
        assertEquals("gt6modern:source_shapeless", reset.get("type").getAsString());
        assertEquals(1, reset.getAsJsonArray("ingredients").size());
        assertEquals(TachometerCraftingRecipeProvider.SENSOR, reset.getAsJsonArray("ingredients").get(0)
            .getAsJsonObject().getAsJsonObject("ingredient").get("item").getAsString());
        for (var recipe : recipes.values()) {
            assertEquals(Set.of("id", "count"), recipe.getAsJsonObject("result").keySet());
            assertEquals(TachometerCraftingRecipeProvider.SENSOR, recipe.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
            String symbol = recipe == assembly ? "aRegistry.add" : "CR.shapeless";
            var source = recipe.getAsJsonObject("source");
            assertEquals(TachometerCraftingRecipeProvider.LEGACY, source.get("legacyPath").getAsString());
            assertEquals("1998", source.get("legacyLines").getAsString());
            assertEquals(symbol, source.get("legacySymbol").getAsString());
            assertEquals("source/" + TachometerCraftingRecipeProvider.LEGACY + "#L1998#" + symbol
                + "@3703e40308c8c030763fd6297dea8b210d2a77b1", source.get("sourceEntryKey").getAsString());
        }
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        String line = Files.readAllLines(root.resolve("legacy-reference/" + TachometerCraftingRecipeProvider.LEGACY)).get(1997);
        for (String literal : List.of("31019", "\"WGW\", \"YXY\", \"WPW\"", "OP.wireFine.dat(MT.RedAlloy)",
                "OP.plateDouble.dat(MT.TinAlloy)", "OD.blockGlassColorless", "IL.Tacho_Meter", "OP.gearGt.dat(MT.Brass)",
                "CR.shapeless(aRegistry.getItem(), CR.DEF_NCC")) assertTrue(line.contains(literal), literal);
    }

    @Test void componentIngredientsRejectCheapFormsAndWrongMaterials() {
        var key = TachometerCraftingRecipeProvider.recipes().get("tachometer").getAsJsonObject("key");
        var registry = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY).createSerializationContext(JsonOps.INSTANCE);
        for (String[] binding : List.of(new String[] {"W", "wire_fine", "red_alloy", "wire_gt01"},
                new String[] {"Y", "gear_gt", "brass", "gear_gt_small"}, new String[] {"P", "plate_double", "tin_alloy", "plate"})) {
            var json = ingredient(key, binding[0]);
            assertEquals("neoforge:components", json.get("type").getAsString());
            assertEquals("gt6modern:form_" + binding[1], json.get("items").getAsString());
            assertEquals("gt6modern:" + binding[2], json.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            Ingredient actual = Ingredient.CODEC.parse(registry, json).getOrThrow();
            assertTrue(actual.test(MaterialFormStacks.create(MaterialId.parse("gt6modern:" + binding[2]), binding[1], 1)));
            assertFalse(actual.test(MaterialFormStacks.create(MaterialId.parse("gt6modern:iron"), binding[1], 1)));
            assertFalse(actual.test(MaterialFormStacks.create(MaterialId.parse("gt6modern:" + binding[2]), binding[3], 1)));
        }
    }

    @Test void writesExactlyTwoRecipesAndStableSecondRun(@TempDir Path root) throws Exception {
        var provider = new TachometerCraftingRecipeProvider(new PackOutput(root));
        assertFalse(provider.getName().isBlank());
        provider.run(CachedOutput.NO_CACHE).join();
        List<Path> paths;
        try (var files = Files.walk(root)) { paths = files.filter(Files::isRegularFile).sorted().toList(); }
        assertEquals(2, paths.size());
        var bytes = new java.util.ArrayList<byte[]>();
        for (var path : paths) bytes.add(Files.readAllBytes(path));
        for (var entry : TachometerCraftingRecipeProvider.recipes().entrySet())
            assertEquals(entry.getValue(), JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b04/" + entry.getKey() + ".json"))));
        provider.run(CachedOutput.NO_CACHE).join();
        for (int i = 0; i < paths.size(); i++) assertArrayEquals(bytes.get(i), Files.readAllBytes(paths.get(i)));
    }

    private static JsonObject ingredient(JsonObject key, String symbol) {
        return key.getAsJsonObject(symbol).getAsJsonObject("ingredient");
    }
}
