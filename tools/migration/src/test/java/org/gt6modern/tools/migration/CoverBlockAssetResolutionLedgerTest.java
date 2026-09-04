// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks resolution 038 to the 26 production-used, byte-identical cover surface assets. */
class CoverBlockAssetResolutionLedgerTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));
    private static final String BATCH_ID = "038-t128-assets-cover-blocks";
    private static final String DECISION = "D047";
    private static final String KEYSET_SHA256 =
        "b0124dda9e5f06c0bef7c13bc5dbf89be59507df74ba287f723b25a340c65800";
    private static final Set<String> TEST_EVIDENCE = Set.of(
        "CoverBlockAssetResolutionLedgerTest",
        "SpecializedCoverAssetLockTest",
        "GeneratedStarterResourcesTest"
    );

    private static final List<Asset> ASSETS = List.of(
        asset("assets/textures-blocks-machines-covers-base.png-63f6001eccda8fdd",
            "base.png", "base", "1e69e5b9205f64da1f3f24b6f717ce5e95d9b11394769cbccc820852789f8bdc"),
        asset("assets/textures-blocks-machines-covers-coverswitch-base.png-586bfd0d1e2d92f7",
            "coverswitch/base.png", "coverswitch/base", "29775ad9a45b231e3725fe4336a2f00b35b6ecf1568cf9f66b15b6d646a58db7"),
        asset("assets/textures-blocks-machines-covers-coverswitch-circuit.png-5f27db5004613801",
            "coverswitch/circuit.png", "coverswitch/circuit", "c7a5e3ba9a69ee6c43146d098dec8d582be88aff2bc9d6222775bfc050e46bf6"),
        asset("assets/textures-blocks-machines-covers-filterfluid-inverted.png-b835fdc2c0fb8405",
            "filterfluid/inverted.png", "filterfluid/inverted", "46232aae011f38ef95c897f32ee5f4e2d58577ad773022174d15acb014606600"),
        asset("assets/textures-blocks-machines-covers-filterfluid-normal.png-9713f3946e844566",
            "filterfluid/normal.png", "filterfluid/normal", "7b702c34170fe65b3f1998916fb054af02578835813ecd0f40d44999b07d04f8"),
        asset("assets/textures-blocks-machines-covers-filteritem-inverted.png-a70333a56b8562b5",
            "filteritem/inverted.png", "filteritem/inverted", "a61b9b8e49fbd86c10abe840264398de8c71f0f02f1a8ecb092d9231fe00bd39"),
        asset("assets/textures-blocks-machines-covers-filteritem-normal.png-120e2d60feb41992",
            "filteritem/normal.png", "filteritem/normal", "142c9ef5b8327f195273557ede3bb2e77b83a1a8881e1b81bd76e27f9c0c7d4c"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-0.png-79ac77b935440899",
            "redstoneemitter/0.png", "redstoneemitter/0", "da225602274cd7769c7ce7c74e23d29f84cd6e08d77f3a6cedf5cc8f7efa1cc7"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-1.png-22ec6d1ec7226b2b",
            "redstoneemitter/1.png", "redstoneemitter/1", "a407c167ef8365400016a797e34577a8d9c9b6da6e7049d0b7a280307b7c0731"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-10.png-a796aed31516a2d2",
            "redstoneemitter/10.png", "redstoneemitter/10", "b4025444ec680bc3cbc8f22bd66fb8c4c64294fbbea8ed932c83cbc917bbf23a"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-11.png-605d3725a66f3c10",
            "redstoneemitter/11.png", "redstoneemitter/11", "cab01fef8674e5611ec99e5a87b0595ec1e4df8379a10b6c9f4806c30550a592"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-12.png-a4af854064489fb2",
            "redstoneemitter/12.png", "redstoneemitter/12", "1eba237ba18bd29f2800e326118adba65a39dbf0dca9fb037d3fd6bbc96aea85"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-13.png-394e4ce9734e8cfb",
            "redstoneemitter/13.png", "redstoneemitter/13", "4d02bba819e7368ae9b8ef5441fca9d586ddc37f4a9b3b553af2802fa2e923c3"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-14.png-2d7645eff4fabac9",
            "redstoneemitter/14.png", "redstoneemitter/14", "3ac3ffc4f17a13b6ffdb9ed2c18f845100315854467acdec0c45b7ca772969d0"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-15.png-33d2d71875cb2093",
            "redstoneemitter/15.png", "redstoneemitter/15", "797d94f589520541dfb74922a86e1f40b48454a3083880e23a78e620504caa48"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-2.png-6bcbe806ceab4458",
            "redstoneemitter/2.png", "redstoneemitter/2", "622d6f2a90b342366a98180f0a4b8a257b4c718908abd2b96deae4f6a9f1a0f1"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-3.png-2695bf70da741426",
            "redstoneemitter/3.png", "redstoneemitter/3", "d0d30c15da3f7bcddadbd347a99756e3c59c17870ba00238dc9e771290ee2b3f"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-4.png-4be6b2d13074f8b3",
            "redstoneemitter/4.png", "redstoneemitter/4", "ffb243256575a2e80a6a18cf1aa057241959b745ee02ce50b420a03933d94a6a"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-5.png-bcc9ea27cda7f5e5",
            "redstoneemitter/5.png", "redstoneemitter/5", "751b8ced7db40f0a5b284d1763f4b1d03fb4a559f73277da8c389ca7502bb8bf"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-6.png-698903e9ee59fa93",
            "redstoneemitter/6.png", "redstoneemitter/6", "bd47d5cd7bb3ed1fc17d30c4c405716c46246f359a276c56be8d5f0282ff33f5"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-7.png-3499b067aad7ec2d",
            "redstoneemitter/7.png", "redstoneemitter/7", "945780fdf0e036b853ac844fdd9e2fc17bb5740098a6b48786c6f1389391b9a2"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-8.png-81117c3a762fc409",
            "redstoneemitter/8.png", "redstoneemitter/8", "50577244ea9ba4406d6541eda6e042ec2f284bb1fce673293ae726faf0ab45cc"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-9.png-91396ac7076f5cd5",
            "redstoneemitter/9.png", "redstoneemitter/9", "e09830ea78842c0b11d1e9f0e9be0fb697859177be7e6ab684363c0fc7ab2b20"),
        asset("assets/textures-blocks-machines-covers-redstoneemitter-underlay.png-caaadf1acf713741",
            "redstoneemitter/underlay.png", "redstoneemitter/underlay", "5951db3704bfc3346837196c66207e99e58a26e9079abfaa2376fb3e87962c37"),
        asset("assets/textures-blocks-machines-covers-shutter-inverted.png-1f9aa65d7759dcf6",
            "shutter/inverted.png", "shutter/inverted", "f028857975fd9b231b9d4a79b5c2c18d6d95d41be6bbbecec85fa35ccb9a5db6"),
        asset("assets/textures-blocks-machines-covers-shutter-normal.png-b722d4c69ca5ea34",
            "shutter/normal.png", "shutter/normal", "ba4629fca0823fc13e82ae33ecf3fded2fa23ec27f6b9ff8b47fecd8df9caadd")
    );

    @Test
    void claimedKeysetIsExactAndStillNamesTwentySixUnreviewedInventoryRows() throws Exception {
        List<String> keys = ASSETS.stream().map(Asset::sourceEntryKey).toList();
        assertEquals(keys.stream().sorted().toList(), keys);
        assertEquals(26, keys.size());
        assertEquals(KEYSET_SHA256, sha256(String.join("\n", keys).getBytes(StandardCharsets.UTF_8)));

        JsonArray inventory = load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("assets");
        Map<String, JsonObject> byKey = new HashMap<>();
        for (JsonElement element : inventory) {
            JsonObject row = element.getAsJsonObject();
            if (keys.contains(row.get("entryKey").getAsString())) {
                assertEquals(null, byKey.put(row.get("entryKey").getAsString(), row));
            }
        }
        assertEquals(26, byKey.size());
        for (Asset asset : ASSETS) {
            JsonObject row = byKey.get(asset.sourceEntryKey());
            assertNotNull(row);
            assertEquals(asset.legacyId(), row.get("legacyId").getAsString());
            assertEquals("UNREVIEWED", row.get("reviewState").getAsString());
            JsonObject source = row.getAsJsonObject("source");
            assertEquals(1, source.get("line").getAsInt());
            assertEquals("src/main/resources/assets/gregtech/" + asset.legacyId(),
                source.get("path").getAsString());
            assertEquals(asset.sha256(), source.get("fileSha256").getAsString());
        }
    }

    @Test
    void resolution038ContainsOnlyExactMigratedTargetsAndEvidence() throws IOException {
        JsonObject batch = load("migration/resolutions/038-t128-assets-cover-blocks.json");
        assertEquals(BATCH_ID, batch.get("batchId").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals(26, batch.get("scopeEntryCount").getAsInt());
        assertEquals(26, batch.get("terminalEntryCount").getAsInt());
        JsonArray entries = batch.getAsJsonArray("entries");
        assertEquals(26, entries.size());

        List<String> actualOrder = new ArrayList<>();
        Map<String, Asset> expectedByKey = assetsByKey();
        for (JsonElement element : entries) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            actualOrder.add(key);
            Asset asset = expectedByKey.get(key);
            assertNotNull(asset, "out-of-scope resolution " + key);
            assertEquals("MIGRATED", row.get("resolution").getAsString());
            assertEquals(asset.target(), row.get("target").getAsString());
            assertEquals(DECISION, row.get("decision").getAsString());
            assertTrue(row.get("evidence").getAsString().contains(asset.sha256()));
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        }
        assertEquals(actualOrder.stream().sorted().toList(), actualOrder);
    }

    @Test
    void pinnedAndModernFilesHaveTheExactSameLockedBytes() throws Exception {
        for (Asset asset : ASSETS) {
            Path legacy = ROOT.resolve("legacy-reference/src/main/resources/assets/gregtech")
                .resolve(asset.legacyId());
            Path modern = ROOT.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover")
                .resolve(asset.modernRelativePath());
            assertTrue(Files.isRegularFile(legacy), "missing pinned legacy file " + asset.legacyId());
            assertTrue(Files.isRegularFile(modern), "missing modern target " + asset.target());
            byte[] legacyBytes = Files.readAllBytes(legacy);
            byte[] modernBytes = Files.readAllBytes(modern);
            assertArrayEquals(legacyBytes, modernBytes, asset.legacyId());
            assertEquals(asset.sha256(), sha256(legacyBytes));
            assertEquals(asset.sha256(), sha256(modernBytes));
        }
    }

    @Test
    void generatedLedgerAndProductionRendererBindEveryResolvedTarget() throws IOException {
        JsonArray ledger = load("migration/generated/semantic-coverage-ledger.json")
            .getAsJsonArray("entries");
        Map<String, Asset> expectedByKey = assetsByKey();
        Map<String, JsonObject> actualByKey = new HashMap<>();
        for (JsonElement element : ledger) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            if (expectedByKey.containsKey(key)) {
                assertEquals(null, actualByKey.put(key, row));
            }
        }
        assertEquals(26, actualByKey.size());
        for (Asset asset : ASSETS) {
            JsonObject row = actualByKey.get(asset.sourceEntryKey());
            assertEquals("MIGRATED", row.get("resolution").getAsString());
            assertEquals(asset.target(), row.get("target").getAsString());
            assertEquals(DECISION, row.get("decision").getAsString());
            assertEquals(BATCH_ID, row.get("reviewSource").getAsString());
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        }

        String renderer = withoutWhitespace(Files.readString(ROOT.resolve(
            "neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"
        ), StandardCharsets.UTF_8));
        for (String binding : List.of(
            "texture(\"base\")",
            "texture(\"filteritem/\"+filterMode(visual))",
            "texture(\"filterfluid/\"+filterMode(visual))",
            "texture(\"coverswitch/base\")",
            "texture(\"coverswitch/circuit\")",
            "texture(\"shutter/\"+mode)",
            "texture(\"redstoneemitter/underlay\")",
            "texture(\"redstoneemitter/\"+redstoneSignal(visual))",
            "ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID,\"block/legacy/cover/\"+path)"
        )) {
            assertTrue(renderer.contains(binding), "missing production renderer binding " + binding);
        }
    }

    private static Asset asset(String key, String legacyRelative, String modernRelative, String sha256) {
        return new Asset(
            key,
            "textures/blocks/machines/covers/" + legacyRelative,
            modernRelative + ".png",
            "assets/gt6modern/textures/block/legacy/cover/" + modernRelative + ".png",
            sha256
        );
    }

    private static Map<String, Asset> assetsByKey() {
        Map<String, Asset> result = new HashMap<>();
        for (Asset asset : ASSETS) {
            assertEquals(null, result.put(asset.sourceEntryKey(), asset));
        }
        return result;
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> result = new HashSet<>();
        for (JsonElement element : array) {
            result.add(element.getAsString());
        }
        return result;
    }

    private static JsonObject load(String relativePath) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relativePath), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static String sha256(byte[] bytes) {
        try {
            return java.util.HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(bytes)
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError("SHA-256 is required by the JRE", exception);
        }
    }

    private static String withoutWhitespace(String value) {
        return value.replaceAll("\\s+", "");
    }

    private record Asset(
        String sourceEntryKey,
        String legacyId,
        String modernRelativePath,
        String target,
        String sha256
    ) {
    }
}
