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
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.SoundType;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.NativeWoodStorageVariant;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class NativeWoodStorageAssetsTest {
    private static final String[] SOURCE_SHA256 = {
        "planks_rubber|d76f4824f593e4af6e11ecfb09c3e970e4e67edd434ad0f923689da7c2e218c1",
        "planks_maple|9e20fa4143f60cb3265d088e2011d2b69bbd3bae65e0ec776626c8c7e6afd001",
        "planks_willow|0d96dcc6a354eb8bd5dfade38fe63e3215f287efc32900f330483c8ddac1641d",
        "planks_bluemahoe|fb3b2c1830a791f488cf6e053590ca29a274194f2f095f7cede58915827fb23b",
        "planks_hazel|d12ad280486b25e3657fdb8cd257ad9c4e3f3161fe66483b76fefb672d755ab4",
        "planks_cinnamon|259aac27015ec71eb1d411a774335aeaf65f9e9245dfb2ffb7e600174587425c",
        "planks_coconut|18d5fb258d2179269da0128b4e4898e352e2c76fa679003df86596d0db61ba6c",
        "planks_rainbowood|f4f8d4d2ed48abaddc0f0b0d44d0d40e096f7782cbe09fbdc1626818cd4ec5c1",
        "planks_compressed|05833a385204067898f9c419292c6fcfed9e7a7c5bdf058afd3d8650132f6af6",
        "planks_wood|f7acb1dfd1f99ef5181b3a420992099f2113adfc3972e0da5ad7fa012129838f",
        "planks_treated|9c52676da53fdbfba14b0db71a89e6e06de29da580c581cd825ef2aaf1c57b15",
        "crate|fa9914f6c40fdc9917ecedbe41d9abc20c908ceb739b8098790d06132b1db10a",
        "planks_dry|26ac89e1909e7f5d968c05b9439b9434b7868cc9fbf3026426157890964617da",
        "planks_rotten|10dca5e5d61f3dea289970f95ffb6ad5c79bc6478cee3d47912dddb9db03e36e",
        "planks_mossy|d387a632e1251225840eac4f0dbb2b5edf2be11417937923e500ea7cf64f8768",
        "planks_frozen|ca2f1fe29e5771d8f87835c96b8494815695ed2dedfa3b4608511ca8193d7091",
        "planks_bluespruce|cdcd1a00aee8a52286297aba277b4f14cb71aaab936b8b3712e5e3808dee6821",
    };

    @Test void allFramesUseExactExistingSourceSpritesAndUnchangedGeometryWithoutMaterialLayers() throws Exception {
        for (var wood : NativeWoodStorageVariant.values()) for (boolean shelf : new boolean[]{true, false}) {
            var model = MachineBlockAssetsProvider.nativeWoodStorageModel(wood, shelf);
            assertEquals(wood.texture(), model.getAsJsonObject("textures").get("wood").getAsString());
            assertEquals("#wood", model.getAsJsonObject("textures").get("particle").getAsString());
            var reference = shelf ? MachineBlockAssetsProvider.bookshelfModelJson("oak") : MachineBlockAssetsProvider.bottleCrateModel("oak");
            assertEquals(reference.get("elements"), model.get("elements"));
            assertEquals(shelf ? 6 : 9, model.getAsJsonArray("elements").size());
            for (String forbidden : List.of("tintindex", "emissive", "neoforge:emissivity", "oak_planks", "iron_block", "casingmachine"))
                assertFalse(model.toString().contains(forbidden), wood.woodName() + forbidden);
            for (var texture : model.getAsJsonObject("textures").entrySet()) {
                String path = texture.getValue().getAsString();
                if (path.startsWith("#")) continue;
                var textureId = ResourceLocation.parse(path);
                try (var stream = getClass().getResourceAsStream("/assets/" + textureId.getNamespace() + "/textures/" + textureId.getPath() + ".png")) {
                    assertNotNull(stream, path); assertNotNull(javax.imageio.ImageIO.read(stream));
                }
            }
            var id = ResourceLocation.parse(wood.id(shelf).toString());
            var state = MachineBlockAssetsProvider.bookshelfBlockstateJson(id);
            assertEquals(Set.of("facing=north", "facing=east", "facing=south", "facing=west"), state.getAsJsonObject("variants").keySet());
            assertEquals(state, json("/assets/gt6modern/blockstates/" + id.getPath() + ".json"));
            assertEquals(model, json("/assets/gt6modern/models/block/" + id.getPath() + ".json"));
            assertEquals("gt6modern:block/" + id.getPath(), json("/assets/gt6modern/models/item/" + id.getPath() + ".json").get("parent").getAsString());
        }
    }

    @Test void seventeenSpritesMatchThePinnedCc0BytesAndEveryNameAndPhysicalPropertyIsExplicit() throws Exception {
        for (String pair : SOURCE_SHA256) {
            var fields = pair.split("\\|");
            try (var stream = getClass().getResourceAsStream("/assets/gt6modern/textures/block/legacy/standalone/iconsets/" + fields[0] + ".png")) {
                assertNotNull(stream); assertEquals(fields[1], HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes())));
            }
        }
        var en = json("/assets/gt6modern/lang/en_us.json"); var zh = json("/assets/gt6modern/lang/zh_cn.json");
        var axes = json("/data/minecraft/tags/block/mineable/axe.json").getAsJsonArray("values");
        for (var wood : NativeWoodStorageVariant.values()) for (boolean shelf : new boolean[]{true, false}) {
            var entry = MachineCatalog.loadDefault().get(wood.id(shelf)).orElseThrow();
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get(); var state = block.defaultBlockState();
            assertEquals(SoundType.WOOD, state.getSoundType());
            assertEquals(shelf ? 2F : .5F, state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
            assertEquals(2F, block.getExplosionResistance()); assertEquals(0, state.getLightEmission());
            assertEquals(wood.maxItemStack(shelf), block.asItem().getDefaultInstance().getMaxStackSize());
            for (Direction face : Direction.values()) {
                assertEquals(150, block.getFlammability(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, face));
                assertEquals(150, block.getFireSpreadSpeed(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, face));
            }
            assertTrue(axes.asList().stream().anyMatch(value -> value.getAsString().equals(entry.id().toString())));
            String key = "machine.gt6modern.variant." + entry.id().path().replace('/', '.');
            assertEquals(StarterTranslations.replayParameterizedMachineName(entry, false), en.get(key).getAsString());
            assertEquals(StarterTranslations.replayParameterizedMachineName(entry, true), zh.get(key).getAsString());
            assertFalse(en.get(key).getAsString().isBlank()); assertTrue(zh.get(key).getAsString().endsWith(shelf ? "书架" : "瓶架"));
        }
        assertEquals("Rainbowood Bookshelf", en.get("machine.gt6modern.variant.machine.storage_item.7099").getAsString());
        assertEquals("虹木书架", zh.get("machine.gt6modern.variant.machine.storage_item.7099").getAsString());
        assertEquals("板条箱木瓶架", zh.get("machine.gt6modern.variant.machine.storage_item.8763").getAsString());
    }
    private static JsonObject json(String path) throws Exception {
        try (var stream = NativeWoodStorageAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path); return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
