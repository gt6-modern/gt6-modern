// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.SoundType;
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.gt6modern.neoforge.machine.CatalogLockerBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class ChestLockerAssetsTest {
    @Test void all180ProductsUseSourceSheetsOrNormalLockerLayersAndGeneratedResources() throws Exception {
        assertEquals(180, MaterialChestLockerVariant.all().size());
        for (var variant : MaterialChestLockerVariant.all()) {
            var id = ResourceLocation.parse(variant.entry().id().toString());
            var actual = json("/assets/gt6modern/models/block/" + id.getPath() + ".json");
            var state = json("/assets/gt6modern/blockstates/" + id.getPath() + ".json");
            if (variant.chest()) {
                assertEquals(MachineBlockAssetsProvider.materialChestWorldModel(variant.woodChest()), actual);
                assertEquals(0, actual.getAsJsonArray("elements").size(), "world must not duplicate the animated chest");
                assertEquals(MachineBlockAssetsProvider.bookshelfBlockstateJson(id), state);
                assertEquals(MachineBlockAssetsProvider.materialChestItemModel(variant.woodChest()),
                    json("/assets/gt6modern/models/item/" + id.getPath() + ".json"));
            } else {
                assertEquals(MachineBlockAssetsProvider.materialLockerModel(false), actual);
                assertEquals(MachineBlockAssetsProvider.materialLockerBlockstate(id), state);
                assertLockerLayers(actual, false);
                var variants = state.getAsJsonObject("variants");
                assertEquals(Set.of("facing=north", "facing=south", "facing=west", "facing=east", "facing=up", "facing=down"), variants.keySet());
                for (String side : List.of("up", "down")) {
                    var vertical = variants.getAsJsonObject("facing=" + side);
                    assertEquals("gt6modern:block/machine/storage_item/locker_vertical", vertical.get("model").getAsString());
                    assertFalse(vertical.has("x")); assertFalse(vertical.has("y"));
                }
                assertEquals("gt6modern:block/" + id.getPath(),
                    json("/assets/gt6modern/models/item/" + id.getPath() + ".json").get("parent").getAsString());
            }
        }
        assertEquals(MachineBlockAssetsProvider.materialChestClosedModel(),
            json("/assets/gt6modern/models/block/machine/storage_item/metal_chest_closed.json"));
        assertEquals(MachineBlockAssetsProvider.materialChestClosedModel(true),
            json("/assets/gt6modern/models/block/machine/storage_item/wood_chest_closed.json"));
        var vertical = json("/assets/gt6modern/models/block/machine/storage_item/locker_vertical.json");
        assertEquals(MachineBlockAssetsProvider.materialLockerModel(true), vertical);
        assertLockerLayers(vertical, true);
    }

    @Test void closedItemUsesThreeSourceCuboidsTwiceAndTintOnlyOnColoredSheet() {
        for (boolean wood : new boolean[]{false, true}) {
        var model = MachineBlockAssetsProvider.materialChestClosedModel(wood);
        assertEquals("gt6modern:block/machine/chests/" + (wood ? "wood" : "metal") + "_colored", model.getAsJsonObject("textures").get("base").getAsString());
        assertEquals("gt6modern:block/machine/chests/" + (wood ? "wood" : "metal") + "_plain", model.getAsJsonObject("textures").get("overlay").getAsString());
        var elements = model.getAsJsonArray("elements"); assertEquals(6, elements.size());
        List<List<Integer>> from = List.of(List.of(1, 9, 1), List.of(7, 7, 0), List.of(1, 0, 1));
        List<List<Integer>> to = List.of(List.of(15, 14, 15), List.of(9, 11, 1), List.of(15, 10, 15));
        for (int i = 0; i < 6; i++) {
            var element = elements.get(i).getAsJsonObject();
            for (int axis = 0; axis < 3; axis++) {
                assertEquals(from.get(i % 3).get(axis), element.getAsJsonArray("from").get(axis).getAsInt());
                assertEquals(to.get(i % 3).get(axis), element.getAsJsonArray("to").get(axis).getAsInt());
            }
            for (var face : element.getAsJsonObject("faces").entrySet()) {
                var value = face.getValue().getAsJsonObject();
                assertEquals(i < 3 ? "#base" : "#overlay", value.get("texture").getAsString());
                if (i < 3) assertEquals(0, value.get("tintindex").getAsInt()); else assertFalse(value.has("tintindex"));
                assertFalse(value.has("cullface"), "inset inventory shell is not a full cube");
            }
        }
    }

    }

    @Test void importedChestSheetsRetainExactSourceBytesDimensionsAndNonOpaqueMasks() throws Exception {
        for (var source : Map.of("metal_colored", "bab03ea9a433e056c2f409ee2420ee158c2f0ef10c202f4122cc8b74f0a38b85",
                "metal_plain", "a56077a276dabe1d428f9f28748237a458a419c2603c45e804f14988cd28889f",
                "wood_colored", "2173d8eee124c6c2256c953af27bca7fe25abe5de5e138d4ba2121aef538c1cc",
                "wood_plain", "8bac47ce679cb8b9b8a5184878683986fb27538a8214ccc49d2e6fb4ace4c119").entrySet()) {
            String path = "/assets/gt6modern/textures/block/machine/chests/" + source.getKey() + ".png";
            try (var stream = getClass().getResourceAsStream(path)) {
                assertNotNull(stream); byte[] bytes = stream.readAllBytes();
                assertEquals(source.getValue(), HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
                var image = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                assertEquals(64, image.getWidth()); assertEquals(64, image.getHeight());
                assertEquals(0, image.getRGB(63, 63) >>> 24);
            }
        }
        for (String layer : List.of("colored", "overlay")) for (String side : List.of("bottom", "top", "front", "back", "side")) {
            try (var stream = getClass().getResourceAsStream("/assets/gt6modern/textures/block/machine/lockers/normal/" + layer + "/" + side + ".png")) {
                assertNotNull(stream); assertNotNull(javax.imageio.ImageIO.read(stream));
            }
        }
    }

    @Test void physicalPropertiesKeepChestInsetLockerFullCubeAndNeitherEmitsLightAndOnlyWoodBurns() {
        for (var variant : MaterialChestLockerVariant.all()) {
            var entry = variant.entry();
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            var state = block.defaultBlockState();
            assertEquals(variant.woodChest() ? SoundType.WOOD : SoundType.METAL, state.getSoundType());
            assertEquals(Float.parseFloat(entry.hardness()), state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
            assertEquals(Float.parseFloat(entry.resistance()), block.getExplosionResistance());
            assertEquals(!variant.woodChest(), state.requiresCorrectToolForDrops()); assertEquals(0, state.getLightEmission());
            for (Direction side : Direction.values()) {
                assertEquals(variant.woodChest() ? 150 : 0, block.getFlammability(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side));
                assertEquals(variant.woodChest() ? 150 : 0, block.getFireSpreadSpeed(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side));
            }
            var box = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds();
            if (variant.chest()) {
                assertEquals(new net.minecraft.world.phys.AABB(1 / 16D, 0, 1 / 16D, 15 / 16D, 14 / 16D, 15 / 16D), box);
                assertFalse(state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
                for (Direction side : Direction.values()) assertFalse(state.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side));
            } else {
                assertInstanceOf(CatalogLockerBlock.class, block);
                assertEquals(Direction.UP, state.getValue(CatalogLockerBlock.FACING));
                assertEquals(Set.of(Direction.values()), Set.copyOf(CatalogLockerBlock.FACING.getPossibleValues()));
                assertEquals(new net.minecraft.world.phys.AABB(0, 0, 0, 1, 1, 1), box);
            }
            assertEquals(variant.maxItemStack(), block.asItem().getDefaultInstance().getMaxStackSize());
        }
    }

    private static void assertLockerLayers(JsonObject model, boolean vertical) {
        var elements = model.getAsJsonArray("elements"); assertEquals(2, elements.size());
        for (int index = 0; index < 2; index++) {
            var faces = elements.get(index).getAsJsonObject().getAsJsonObject("faces");
            for (var face : faces.entrySet()) {
                var value = face.getValue().getAsJsonObject();
                String texture = switch (face.getKey()) {
                    case "up" -> "top"; case "down" -> "bottom";
                    case "north" -> vertical ? "side" : "front";
                    case "south" -> vertical ? "side" : "back"; default -> "side";
                };
                assertEquals("#" + (index == 0 ? "" : "overlay_") + texture, value.get("texture").getAsString());
                if (index == 0) assertEquals(0, value.get("tintindex").getAsInt()); else assertFalse(value.has("tintindex"));
            }
        }
    }

    private static JsonObject json(String path) throws Exception {
        try (var stream = ChestLockerAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
