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

/** Locks resolution 037 to the five exact D047 cover item assets and their live models. */
class T128CoverItemAssetResolutionTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));
    private static final String BATCH_ID = "037-t128-assets-cover-items";
    private static final String DECISION = "D047";
    private static final String KEYSET_SHA256 =
        "2e326d8419dc35ed569f1fa16adfbde73627f7ff8398cbabb6bd51c35300ba17";
    private static final Set<String> TEST_EVIDENCE = Set.of(
        "T128CoverItemAssetResolutionTest",
        "SpecializedCoverAssetLockTest",
        "GeneratedStarterResourcesTest"
    );

    private static final List<Asset> ASSETS = List.of(
        asset(1021, "074945cabb6cfed2", "redstone_emitter_cover", "redstone_emitter",
            "f29f37723c614aa3d5aa9a8e0820314ee82ca782684e1511d5d671ac4798f066"),
        asset(1023, "8e649288c489a89c", "item_filter_cover", "item_filter",
            "9cdba56ac64441e1da9bad03b98b1e12977ccf5952a1fca5648b718fc274dcb3"),
        asset(1024, "d6f5a99f52368de4", "fluid_filter_cover", "fluid_filter",
            "46eaf8bbd7af97f44fec13c490425cf2b741dac7d11630d32ce7137147afdcde"),
        asset(1025, "dc2dc22467fd02eb", "cover_controller", "cover_controller",
            "df3a646b093a73d21b71f6286b6255f4a01258a1534b6d2589a4c5e6ea1e9ba1"),
        asset(1026, "e7430290ad283333", "shutter_cover", "shutter",
            "365daaef78dea93560bf8eec0b2d71fa05515c51a2b160509aee3b140a4c859b")
    );

    @Test
    void claimedInventoryKeysetIsExactAndPinned() throws Exception {
        List<String> keys = ASSETS.stream().map(Asset::sourceEntryKey).sorted().toList();
        assertEquals(ASSETS.stream().map(Asset::sourceEntryKey).toList(), keys,
            "asset declarations must stay sourceEntryKey-sorted");
        assertEquals(KEYSET_SHA256, sha256(String.join("\n", keys).getBytes(StandardCharsets.UTF_8)));

        JsonArray inventory = load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("assets");
        Map<String, JsonObject> actualByKey = new HashMap<>();
        Set<String> legacyIds = ASSETS.stream().map(Asset::legacyId).collect(java.util.stream.Collectors.toSet());
        for (JsonElement element : inventory) {
            JsonObject row = element.getAsJsonObject();
            if (legacyIds.contains(row.get("legacyId").getAsString())) {
                assertEquals(null, actualByKey.put(row.get("entryKey").getAsString(), row),
                    "duplicate claimed asset row");
            }
        }
        assertEquals(5, actualByKey.size());
        for (Asset asset : ASSETS) {
            JsonObject row = actualByKey.get(asset.sourceEntryKey());
            assertNotNull(row, "missing pinned inventory row " + asset.sourceEntryKey());
            assertEquals("assets", row.get("category").getAsString());
            assertEquals(asset.legacyId(), row.get("legacyId").getAsString());
            assertEquals("asset-file", row.get("kind").getAsString());
            assertEquals("UNREVIEWED", row.get("reviewState").getAsString());
            JsonObject source = row.getAsJsonObject("source");
            assertEquals(asset.legacySourcePath(), source.get("path").getAsString());
            assertEquals(1, source.get("line").getAsInt());
            assertEquals(asset.sha256(), source.get("fileSha256").getAsString());
        }
    }

    @Test
    void modernFilesAreExactPinnedCopiesAndGeneratedModelsConsumeThem() throws Exception {
        for (Asset asset : ASSETS) {
            Path legacy = ROOT.resolve("legacy-reference").resolve(asset.legacySourcePath());
            Path modern = ROOT.resolve(asset.modernFilePath());
            assertTrue(Files.isRegularFile(legacy), "missing pinned legacy asset " + asset.legacyId());
            assertTrue(Files.isRegularFile(modern), "missing modern asset " + asset.modernFilePath());
            byte[] legacyBytes = Files.readAllBytes(legacy);
            byte[] modernBytes = Files.readAllBytes(modern);
            assertArrayEquals(legacyBytes, modernBytes, "modern bytes drifted for " + asset.legacyId());
            assertEquals(asset.sha256(), sha256(legacyBytes));
            assertEquals(asset.sha256(), sha256(modernBytes));

            JsonObject model = load("neoforge/src/generated/resources/assets/gt6modern/models/item/"
                + asset.modelId() + ".json");
            assertEquals("minecraft:item/generated", model.get("parent").getAsString());
            assertEquals(asset.modelTexture(),
                model.getAsJsonObject("textures").get("layer0").getAsString(),
                "registered item model no longer consumes the migrated texture");
        }
    }

    @Test
    void resolution037ContainsOnlyTheFiveEvidenceBackedMigrations() throws IOException {
        JsonObject batch = load("migration/resolutions/037-t128-assets-cover-items.json");
        assertEquals(1, batch.get("schemaVersion").getAsInt());
        assertEquals(BATCH_ID, batch.get("batchId").getAsString());
        assertEquals("3703e40308c8c030763fd6297dea8b210d2a77b1",
            batch.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals(5, batch.get("scopeEntryCount").getAsInt());
        assertEquals(5, batch.get("terminalEntryCount").getAsInt());

        Map<String, Asset> expectedByKey = byKey();
        JsonArray entries = batch.getAsJsonArray("entries");
        assertEquals(5, entries.size());
        List<String> actualOrder = new ArrayList<>();
        for (JsonElement element : entries) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            actualOrder.add(key);
            Asset asset = expectedByKey.get(key);
            assertNotNull(asset, "out-of-scope resolution " + key);
            assertEquals("MIGRATED", row.get("resolution").getAsString());
            assertEquals(asset.target(), row.get("target").getAsString());
            assertEquals(DECISION, row.get("decision").getAsString());
            String evidence = row.get("evidence").getAsString();
            assertTrue(evidence.contains(asset.legacyId()));
            assertTrue(evidence.contains(asset.modernFilePath()));
            assertTrue(evidence.contains(asset.sha256()));
            assertTrue(evidence.contains(asset.modelId()));
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        }
        assertEquals(actualOrder.stream().sorted().toList(), actualOrder,
            "resolution entries must stay sourceEntryKey-sorted");
    }

    @Test
    void generatedLedgerCarriesExactlyTheFiveResolvedMappingsWithoutGlobalHashOracle()
        throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Map<String, Asset> expectedByKey = byKey();
        Map<String, JsonObject> actualByKey = new HashMap<>();
        int assetTerminal = 0;
        int assetPartial = 0;
        int assetUnreviewed = 0;
        int assetMigrated = 0;
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if ("assets".equals(row.get("category").getAsString())) {
                switch (row.get("resolution").getAsString()) {
                    case "UNREVIEWED" -> assetUnreviewed++;
                    case "PARTIALLY_MIGRATED" -> assetPartial++;
                    case "MIGRATED" -> {
                        assetTerminal++;
                        assetMigrated++;
                    }
                    default -> assetTerminal++;
                }
            }
            String key = row.get("sourceEntryKey").getAsString();
            if (expectedByKey.containsKey(key)) {
                assertEquals(null, actualByKey.put(key, row), "duplicate generated ledger row");
            }
        }
        assertEquals(5, actualByKey.size());
        for (Asset asset : ASSETS) {
            JsonObject row = actualByKey.get(asset.sourceEntryKey());
            assertNotNull(row);
            assertEquals("MIGRATED", row.get("resolution").getAsString());
            assertEquals(asset.target(), row.get("target").getAsString());
            assertEquals(DECISION, row.get("decision").getAsString());
            assertEquals(BATCH_ID, row.get("reviewSource").getAsString());
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        }

        JsonObject assetSummary = load("migration/generated/semantic-coverage-summary.json")
            .getAsJsonObject("categories").getAsJsonObject("assets");
        assertEquals(assetTerminal, assetSummary.get("terminal").getAsInt());
        assertEquals(assetPartial, assetSummary.get("partiallyMigrated").getAsInt());
        assertEquals(assetUnreviewed, assetSummary.get("unreviewed").getAsInt());
        assertEquals(assetMigrated,
            assetSummary.getAsJsonObject("resolutionCounts").get("MIGRATED").getAsInt());
    }

    private static Asset asset(
        int legacyNumber,
        String keySuffix,
        String modelId,
        String modernName,
        String sha256
    ) {
        String legacyId = "textures/items/gt.multiitem.technological/" + legacyNumber + ".png";
        return new Asset(
            "assets/textures-items-gt.multiitem.technological-" + legacyNumber + ".png-" + keySuffix,
            legacyId,
            "src/main/resources/assets/gregtech/" + legacyId,
            "neoforge/src/main/resources/assets/gt6modern/textures/item/legacy/cover/"
                + modernName + ".png",
            modelId,
            "assets/gt6modern/textures/item/legacy/cover/" + modernName + ".png",
            "gt6modern:item/legacy/cover/" + modernName,
            sha256
        );
    }

    private static Map<String, Asset> byKey() {
        Map<String, Asset> result = new HashMap<>();
        ASSETS.forEach(asset -> assertEquals(null, result.put(asset.sourceEntryKey(), asset)));
        return result;
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> result = new HashSet<>();
        array.forEach(element -> result.add(element.getAsString()));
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

    private record Asset(
        String sourceEntryKey,
        String legacyId,
        String legacySourcePath,
        String modernFilePath,
        String modelId,
        String target,
        String modelTexture,
        String sha256
    ) {
    }
}
