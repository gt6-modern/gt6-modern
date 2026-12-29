// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.worldgen.BedrockIndicatorFlower;
import org.gt6modern.core.worldgen.BedrockIndicatorFlowers;
import org.gt6modern.neoforge.block.BedrockIndicatorFlowerBlock;
import org.gt6modern.neoforge.registration.BedrockIndicatorFlowerBlocks;
import org.junit.jupiter.api.Test;

class BedrockIndicatorFlowerResourcesTest {
    private static final Map<String, String> TEXTURE_SHA256 = textureHashes();

    @Test
    void registersExactlyOneGeneratedOnlyBlockPerActiveLegacyIdentity() {
        assertEquals(17, BedrockIndicatorFlowerBlocks.blocks().size());
        for (BedrockIndicatorFlower definition : BedrockIndicatorFlowers.definitions()) {
            var block = BedrockIndicatorFlowerBlocks.block(definition);
            var typed = assertInstanceOf(BedrockIndicatorFlowerBlock.class, block);
            assertEquals(definition, typed.definition());
            assertSame(Items.AIR, block.asItem());
        }
    }

    @Test
    void locksLegacyPlainsAndDesertHostSafety() {
        BedrockIndicatorFlower plains = BedrockIndicatorFlowers.definitions().get(0);
        BedrockIndicatorFlower desert = BedrockIndicatorFlowers.definitions().get(9);

        assertTrue(BedrockIndicatorFlowerBlock.isSupportedGround(
            plains, Blocks.GRASS_BLOCK.defaultBlockState()
        ));
        assertTrue(BedrockIndicatorFlowerBlock.isSupportedGround(
            plains, Blocks.MYCELIUM.defaultBlockState()
        ));
        assertFalse(BedrockIndicatorFlowerBlock.isSupportedGround(
            plains, Blocks.DIRT.defaultBlockState()
        ));
        assertFalse(BedrockIndicatorFlowerBlock.isSupportedGround(
            plains, Blocks.COARSE_DIRT.defaultBlockState()
        ));
        assertTrue(BedrockIndicatorFlowerBlock.isSupportedGround(
            desert, Blocks.SAND.defaultBlockState()
        ));
        assertTrue(BedrockIndicatorFlowerBlock.isSupportedGround(
            desert, Blocks.RED_SAND.defaultBlockState()
        ));
        assertFalse(BedrockIndicatorFlowerBlock.isSupportedGround(
            desert, Blocks.GRASS_BLOCK.defaultBlockState()
        ));
        assertFalse(BedrockIndicatorFlowerBlock.isSupportedGround(
            desert, Blocks.STONE.defaultBlockState()
        ));
    }

    @Test
    void usesLegacyWaterSurfaceBoundsPerDimension() {
        assertEquals(62, BedrockIndicatorFlowerPlacement.waterSurfaceY(
            Level.OVERWORLD, 63
        ));
        assertEquals(31, BedrockIndicatorFlowerPlacement.waterSurfaceY(
            Level.NETHER, 63
        ));
    }

    @Test
    void resourcesLockAllModelsTranslationsAndExactLegacyTextures() throws Exception {
        JsonObject en = json("/assets/gt6modern/lang/en_us.json");
        JsonObject zh = json("/assets/gt6modern/lang/zh_cn.json");
        assertEquals(TEXTURE_SHA256.keySet(), BedrockIndicatorFlowers.definitions().stream()
            .map(definition -> definition.blockId().path().substring(
                "bedrock_indicator_".length()
            ))
            .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new)));

        for (BedrockIndicatorFlower definition : BedrockIndicatorFlowers.definitions()) {
            String blockPath = definition.blockId().path();
            String texturePath = blockPath.substring("bedrock_indicator_".length());
            JsonObject blockstate = json(
                "/assets/gt6modern/blockstates/" + blockPath + ".json"
            );
            assertEquals(
                "gt6modern:block/" + blockPath,
                blockstate.getAsJsonObject("variants")
                    .getAsJsonObject("").get("model").getAsString()
            );
            JsonObject model = json(
                "/assets/gt6modern/models/block/" + blockPath + ".json"
            );
            assertEquals("minecraft:block/cross", model.get("parent").getAsString());
            assertEquals("minecraft:cutout", model.get("render_type").getAsString());
            assertEquals(
                "gt6modern:block/bedrock_indicator/" + texturePath,
                model.getAsJsonObject("textures").get("cross").getAsString()
            );
            assertFalse(resource(
                "/assets/gt6modern/models/item/" + blockPath + ".json"
            ));
            assertFalse(resource(
                "/data/gt6modern/loot_table/blocks/" + blockPath + ".json"
            ));
            String translationKey = "block.gt6modern." + blockPath;
            assertTrue(en.has(translationKey));
            assertTrue(zh.has(translationKey));

            String textureResource = "/assets/gt6modern/textures/block/bedrock_indicator/"
                + texturePath + ".png";
            assertEquals(TEXTURE_SHA256.get(texturePath), sha256(textureResource));
        }
    }

    private static JsonObject json(String path) throws Exception {
        try (InputStream stream = BedrockIndicatorFlowerResourcesTest.class
                .getResourceAsStream(path)) {
            if (stream == null) {
                throw new AssertionError("Missing resource " + path);
            }
            return JsonParser.parseReader(new InputStreamReader(
                stream, StandardCharsets.UTF_8
            )).getAsJsonObject();
        }
    }

    private static boolean resource(String path) {
        return BedrockIndicatorFlowerResourcesTest.class.getResource(path) != null;
    }

    private static String sha256(String path) throws Exception {
        try (InputStream stream = BedrockIndicatorFlowerResourcesTest.class
                .getResourceAsStream(path)) {
            if (stream == null) {
                throw new AssertionError("Missing resource " + path);
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            for (int read; (read = stream.read(buffer)) >= 0;) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        }
    }

    private static Map<String, String> textureHashes() {
        Map<String, String> hashes = new LinkedHashMap<>();
        hashes.put("altered_andesite_buckwheat", "f6838b215d151b1f58333a342850e217529c85df9973be2be8d39f24cede1cb4");
        hashes.put("crosby_buckwheat", "20a6205ada96dea5334bf4fd27a6aa57949fe6a5cc7f07f063a3f669bd83debe");
        hashes.put("alpine_catchfly", "806cd84df4c0ed7988de35f90a8156335d7971d71e3c95d9e5d5369263f6ad96");
        hashes.put("viola_calaminaria", "d69ceced11ebbb2192002957b1eb6d253b078632fd9c03c109e303c2f6248ea3");
        hashes.put("thlaspi_lereschianum", "84e2f1af29fa55d67740965d62d9a4ddc457f29909dea61bf3bc6ad9d78fbf70");
        hashes.put("tufted_evening_primrose", "5e6cf536bc03add36d9bd934b35ca78bb2ff5dcd9a785c80fdaada90ee737175");
        hashes.put("narcissus_sheldonia", "6114c438921b7aeedce4934e8766ace8685a7a3cd1ecb74c7ff27302c53eef06");
        hashes.put("orechid", "9eaeb3b654f27880e906c282910c065e4bc1ad263aa9df4d11876f014b6cf33b");
        hashes.put("vindicator_flower", "7b14320497e66c330107c93677e63e8060b1faefaeb7cb3f86b7c20281cf6432");
        hashes.put("artemisia_tridentata", "ddf8b7b7ca01938f2de3bc751567478d12663387ea31748912bf207fe1d7352b");
        hashes.put("atriplex_canescens", "bffe163e62cda0b21a47d8662aeb36d917e6536f0a22168ced053286f28050ad");
        hashes.put("desert_trumpet", "8a7cd869da3fc1e852aa0a63ed00492c1008d189c394de9326f0b7965ff9e4fb");
        hashes.put("becium_homblei", "93567e747659b7dc2a26995fc3343483e62153ea5331c89a914ef6706179c4a3");
        hashes.put("princes_plume", "31d80262c4a37f5612f37cb88fe0cb256fea974ced4476a825f6a89ba9b04e7f");
        hashes.put("thompsons_locoweed", "80e4d10ba3effba3e749a3c787466ebeda7e9dc946a0863fb18a39f7fc82fe6b");
        hashes.put("pandanus_candelabrum", "c65887975f278302b72d31609c86b28cfc582c463031a366c64cb35b98f2745c");
        hashes.put("tungstus", "ba6e2a58b780fe1225cd3acbf00e31a9edf50fc19e54b69e724c0f2e9512d725");
        return java.util.Collections.unmodifiableMap(hashes);
    }
}
