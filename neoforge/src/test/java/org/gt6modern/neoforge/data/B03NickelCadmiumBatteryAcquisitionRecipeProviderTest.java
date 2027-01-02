// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03NickelCadmiumBatteryAcquisitionRecipeProviderTest {
    private static final List<List<String>> SHAPES = List.of(
        List.of("Wx", "B ", "P "), List.of(" Wx", "PBP", " B "),
        List.of("WxW", "BCB", "PBP"), List.of("WxW", "BCB", "BPB"), List.of("WPW", "BCB", "BBB"));
    private static final List<List<String>> ADVANCED_SHAPES = List.of(
        List.of("Wx", "BC", "P "), List.of("CWx", "PBP", " B "),
        List.of("WxW", "BCB", "PBP"), List.of("WxW", "BCB", "BPB"), List.of("WPW", "BCB", "BBB"));
    private static final int[] CABLES = {28116, 28066, 28366, 28716, 29016};
    private static final int[] VOLTAGES = {8, 32, 128, 512, 2048};
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void exactStableFiveSourceAssembliesAndCodec(@TempDir Path root) throws Exception {
        verifyFamily(root, Family.NICKEL_CADMIUM);
    }

    @Test
    void exactAdvancedLithiumCobaltSourceAssembliesAndCodec(@TempDir Path root) throws Exception {
        verifyFamily(root, Family.LITHIUM_COBALT);
    }

    @Test
    void exactAdvancedLithiumManganeseSourceAssembliesAndCodec(@TempDir Path root) throws Exception {
        verifyFamily(root, Family.LITHIUM_MANGANESE);
    }

    private enum Family {
        NICKEL_CADMIUM(14020, 1044, 20005, "nickel_cadmium_battery_", false),
        LITHIUM_COBALT(14030, 1054, 20007, "lithium_cobalt_battery_", true),
        LITHIUM_MANGANESE(14040, 1064, 20009, "lithium_manganese_battery_", true);

        private final int firstId;
        private final int firstSourceLine;
        private final int filledCellId;
        private final String prefix;
        private final boolean advanced;

        Family(int firstId, int firstSourceLine, int filledCellId, String prefix, boolean advanced) {
            this.firstId = firstId;
            this.firstSourceLine = firstSourceLine;
            this.filledCellId = filledCellId;
            this.prefix = prefix;
            this.advanced = advanced;
        }
    }

    private void verifyFamily(Path root, Family family) throws Exception {
        boolean advanced = family.advanced;
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b03");
        var committed = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        Map<Path, byte[]> snapshots = new HashMap<>();
        try (var paths = Files.list(folder)) {
            assertEquals(296, paths.count());
        }
        var codec = new SourceCraftingRecipe.Serializer();
        for (int tier = 0; tier < CABLES.length; tier++) {
            int id = family.firstId + tier;
            var file = folder.resolve(family.prefix + id + ".json");
            var bytes = Files.readAllBytes(file);
            snapshots.put(file, bytes);
            assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(file))), bytes);
            var json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals((advanced ? ADVANCED_SHAPES : SHAPES).get(tier), json.getAsJsonArray("pattern").asList().stream()
                .map(value -> value.getAsString()).toList());
            var source = json.getAsJsonObject("source");
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(family.firstSourceLine + tier), source.get("legacyLines").getAsString());
            assertEquals((advanced ? "MultiTileEntityBatteryAdvEU" : "MultiTileEntityBatteryEU") + VOLTAGES[tier], source.get("legacySymbol").getAsString());
            var key = json.getAsJsonObject("key");
            assertEquals(!advanced && tier < 2 ? Set.of("W", "B", "P", "x")
                : tier == 4 ? Set.of("W", "B", "P", "C") : Set.of("W", "B", "P", "x", "C"), key.keySet());
            assertEquals("gt6modern:standalone_multi_item_technological_" + family.filledCellId,
                key.getAsJsonObject("B").getAsJsonObject("ingredient").get("item").getAsString());
            var plate = key.getAsJsonObject("P").getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_plate", plate.get("items").getAsString());
            assertEquals("gt6modern:battery_alloy",
                plate.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            var cable = key.getAsJsonObject("W").get("ingredient");
            if (tier == 2) {
                assertEquals(List.of("gt6modern:transport/electric_cable/28366",
                    "gt6modern:transport/electric_cable/28416"), cable.getAsJsonArray().asList().stream()
                    .map(value -> value.getAsJsonObject().get("item").getAsString()).toList());
            } else {
                assertEquals("gt6modern:transport/electric_cable/" + CABLES[tier],
                    cable.getAsJsonObject().get("item").getAsString());
            }
            if (tier < 4) {
                assertEquals("craftingToolWireCutter", key.getAsJsonObject("x").get("tool").getAsString());
            }
            if (advanced || tier >= 2) {
                assertEquals("gt6modern:circuit" + (advanced ? tier + 2 : tier),
                    key.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            }
            assertEquals("gt6modern:machine/battery_box/" + id,
                json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1, json.getAsJsonObject("result").get("count").getAsInt());
            var recipe = codec.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
            assertEquals(tier == 0, recipe.canCraftInDimensions(2, 3));
            var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), REG);
            try {
                codec.streamCodec().encode(buf, recipe);
                var round = codec.streamCodec().decode(buf);
                assertEquals(recipe.source(), round.source());
                assertEquals(recipe.pattern(), round.pattern());
                assertTrue(ItemStack.matches(recipe.result(), round.result()));
            } finally {
                buf.release();
            }
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for (var entry : snapshots.entrySet()) {
            assertArrayEquals(entry.getValue(), Files.readAllBytes(entry.getKey()));
        }
    }
}
