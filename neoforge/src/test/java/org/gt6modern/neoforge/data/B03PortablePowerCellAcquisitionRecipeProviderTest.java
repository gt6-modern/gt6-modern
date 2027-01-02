// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03PortablePowerCellAcquisitionRecipeProviderTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final String MATERIAL_COMPONENT = "gt6modern:material_id";
    private static final String SOURCE_PATH = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";

    @Test
    void exactEmptyCellSourcesStableAndCodecRoundTrip(@TempDir Path root) throws Exception {
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b03");
        try (var paths = Files.list(folder)) { assertEquals(300, paths.count()); }
        try (var paths = Files.walk(root)) { assertEquals(541, paths.filter(Files::isRegularFile).count()); }
        var committed = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        Map<Path, byte[]> snapshots = new HashMap<>();
        var serializer = new SourceCraftingRecipe.Serializer();
        for (int id : List.of(14700, 14600)) {
            boolean hydrogen = id == 14700;
            var file = folder.resolve("portable_power_cell_empty_" + id + ".json");
            var bytes = Files.readAllBytes(file);
            snapshots.put(file, bytes);
            assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(file))), bytes);
            var json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
            assertEquals(hydrogen ? List.of("ACA", "FPF", "ACA") : List.of("VPV", "GFG", "VGV"),
                json.getAsJsonArray("pattern").asList().stream().map(value -> value.getAsString()).toList());
            assertFalse(json.get("mirrored").getAsBoolean());
            var source = json.getAsJsonObject("source");
            assertEquals(SOURCE_PATH, source.get("legacyPath").getAsString());
            assertEquals(hydrogen ? "1095" : "1099", source.get("legacyLines").getAsString());
            assertEquals(hydrogen ? "MultiTileEntityPowerCell" : "MultiTileEntityAneutronicFusion",
                source.get("legacySymbol").getAsString());
            assertEquals("gt6modern:machine/" + (hydrogen ? "battery_box/" : "multiblock_processor/") + id,
                json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1, json.getAsJsonObject("result").get("count").getAsInt());
            var key = json.getAsJsonObject("key");
            if (hydrogen) {
                assertEquals(Set.of("A", "C", "P", "F"), key.keySet());
                assertMaterial(ingredient(key, "A"), "aluminium", "casing_small");
                assertMaterial(ingredient(key, "P"), "platinum", "foil");
                assertEquals("gt6modern:circuit4", ingredient(key, "C").get("tag").getAsString());
                var foils = key.getAsJsonObject("F").getAsJsonArray("ingredient");
                assertEquals(5, foils.size());
                var actual = foils.asList().stream().map(value -> value.getAsJsonObject())
                    .map(value -> {
                        assertEquals("neoforge:components", value.get("type").getAsString());
                        assertEquals("gt6modern:form_foil", value.get("items").getAsString());
                        return value.getAsJsonObject("components").get(MATERIAL_COMPONENT).getAsString();
                    }).collect(Collectors.toSet());
                assertEquals(Set.of("gt6modern:plastic", "gt6modern:hard_plastic", "gt6modern:pvc",
                    "gt6modern:teflon", "gt6modern:bakelite"), actual);
            } else {
                assertEquals(Set.of("V", "P", "G", "F"), key.keySet());
                assertMaterial(ingredient(key, "V"), "vibranium", "plate_gem_tiny");
                assertMaterial(ingredient(key, "G"), "graphene", "foil");
                assertEquals("gt6modern:standalone_multi_item_technological_30502",
                    ingredient(key, "P").get("item").getAsString());
                assertEquals("gt6modern:standalone_multi_item_technological_12105",
                    ingredient(key, "F").get("item").getAsString());
            }
            var recipe = serializer.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
            assertTrue(recipe.canCraftInDimensions(3, 3));
            assertFalse(recipe.canCraftInDimensions(2, 3));
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REG);
            try {
                serializer.streamCodec().encode(buffer, recipe);
                var restored = serializer.streamCodec().decode(buffer);
                assertEquals(recipe.source(), restored.source());
                assertEquals(recipe.pattern(), restored.pattern());
                assertTrue(ItemStack.matches(recipe.result(), restored.result()));
            } finally {
                buffer.release();
            }
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for (var entry : snapshots.entrySet()) {
            assertArrayEquals(entry.getValue(), Files.readAllBytes(entry.getKey()));
        }
    }

    private static JsonObject ingredient(JsonObject keys, String key) {
        return keys.getAsJsonObject(key).getAsJsonObject("ingredient");
    }

    private static void assertMaterial(JsonObject ingredient, String material, String form) {
        assertEquals("neoforge:components", ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_" + form, ingredient.get("items").getAsString());
        assertEquals("gt6modern:" + material, ingredient.getAsJsonObject("components").get(MATERIAL_COMPONENT).getAsString());
    }
}
