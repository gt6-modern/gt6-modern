// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** Locks only the catalog-backed shared-sprite replacements owned by resolution 053. */
class FluidAssetResolution053Test {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String BATCH_ID = "053-t128-fluid-assets-g";
    private static final String FIRST_TARGET = "gt6modern:potion_health_lingering";
    private static final String LAST_TARGET = "gt6modern:potion_poison";
    private static final String KEYSET_SHA256 =
        "c9b043056682e7f7415d46cdc178f4a4741fb9a7ecdc5bf6f593a072b3401368";
    private static final String BINDING_SHA256 =
        "93a614242913833e105fc7d20543476d16c582a41c220dd4095fffda7f33be48";
    private static final String SOURCE_MANIFEST_SHA256 =
        "f12f739db6ff651bea2aac462864744793bdac05231f359a6be7911cd45be08d";
    private static final String STILL_SHA256 =
        "91c13c255ba9394764dcb527dee4afc606313bcc2ce6303b009a6f630d73d681";
    private static final String FLOWING_SHA256 =
        "b73d726d0f89cac7465489d7f0adccfca883857f2e01fe763350272fafe7cb21";
    private static final Set<String> UNJOINABLE_LEGACY_IDS = Set.of(
        "textures/blocks/fluids/cfoam.png",
        "textures/blocks/fluids/cfoam.png.mcmeta",
        "textures/blocks/fluids/dyes.chemical.png",
        "textures/blocks/fluids/dyes.chemical.png.mcmeta",
        "textures/blocks/fluids/dyes.flower.png",
        "textures/blocks/fluids/dyes.flower.png.mcmeta",
        "textures/blocks/fluids/dyes.water.png",
        "textures/blocks/fluids/dyes.water.png.mcmeta",
        "textures/blocks/fluids/lithium.png.mcmeta",
        "textures/blocks/fluids/potion.png",
        "textures/blocks/fluids/potion.png.mcmeta",
        "textures/blocks/fluids/potion.saltywater.png",
        "textures/blocks/fluids/potion.saltywater.png.mcmeta"
    );

    @Test
    void inventoryAndCatalogDeriveExactlyTheOwnedOrdinalRange() throws Exception {
        OwnedBatch owned = deriveOwnedBatch();

        assertEquals(32, owned.targetIds().size());
        assertEquals(64, owned.byKey().size());
        assertEquals(FIRST_TARGET, owned.targetIds().getFirst());
        assertEquals(LAST_TARGET, owned.targetIds().getLast());
        assertEquals(32, owned.byKey().values().stream()
            .filter(asset -> asset.legacyId().endsWith(".png")).count());
        assertEquals(32, owned.byKey().values().stream()
            .filter(asset -> asset.legacyId().endsWith(".png.mcmeta")).count());
        assertTrue(owned.byKey().values().stream()
            .noneMatch(asset -> UNJOINABLE_LEGACY_IDS.contains(asset.legacyId())));

        String keyManifest = String.join("\n", owned.byKey().keySet());
        assertEquals(KEYSET_SHA256, sha256(keyManifest.getBytes(StandardCharsets.UTF_8)));

        TreeSet<String> bindings = new TreeSet<>();
        TreeSet<String> sourceManifest = new TreeSet<>();
        for (OwnedAsset asset : owned.byKey().values()) {
            bindings.add(asset.sourceEntryKey() + "\t" + asset.legacyId()
                + "\t" + asset.targetId());
            sourceManifest.add(asset.legacyId() + "\t" + asset.sourceSha256());
        }
        assertEquals(BINDING_SHA256, sha256(String.join("\n", bindings)
            .getBytes(StandardCharsets.UTF_8)));
        assertEquals(SOURCE_MANIFEST_SHA256, sha256(String.join("\n", sourceManifest)
            .getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void resolution053ContainsOnlyModernReplacementsForTheOwnedBindings() throws Exception {
        OwnedBatch owned = deriveOwnedBatch();
        JsonObject resolution = load("migration/resolutions/053-t128-fluid-assets-g.json");
        assertEquals(BATCH_ID, resolution.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, resolution.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE",
            resolution.get("reviewStatus").getAsString());
        assertEquals("T128-ASSET-FLUID-RENDER-G",
            resolution.get("taskId").getAsString());
        assertEquals(64, resolution.get("runtimeReadyCount").getAsInt());

        Map<String, JsonObject> found = new TreeMap<>();
        Map<String, Integer> perTarget = new TreeMap<>();
        for (JsonElement element : resolution.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            OwnedAsset expected = owned.byKey().get(key);
            assertNotNull(expected, key);
            assertFalse(found.containsKey(key), "duplicate resolution key " + key);
            assertEquals("MODERN_REPLACEMENT", entry.get("resolution").getAsString(), key);
            assertFalse("MIGRATED".equals(entry.get("resolution").getAsString()), key);
            assertEquals(expected.targetId(), entry.get("target").getAsString(), key);
            assertEquals("D072", entry.get("decision").getAsString(), key);
            String evidence = entry.get("evidence").getAsString();
            assertTrue(evidence.contains(expected.legacyId()), key);
            assertTrue(evidence.contains(expected.targetId()), key);
            assertTrue(evidence.contains("shared block-atlas sprites"), key);
            Set<String> tests = strings(entry.getAsJsonArray("testEvidence"));
            assertTrue(tests.contains("CompleteFluidCatalogTest"), key);
            assertTrue(tests.contains("FluidTypeClientExtensionTest"), key);
            assertTrue(tests.contains("FluidAssetResolution053Test"), key);
            perTarget.merge(expected.targetId(), 1, Integer::sum);
            found.put(key, entry);
        }
        assertEquals(owned.byKey().keySet(), found.keySet());
        assertEquals(owned.targetIds().stream().collect(
            java.util.stream.Collectors.toMap(
                target -> target,
                target -> 2,
                (left, right) -> left,
                TreeMap::new
            )
        ), perTarget);
    }

    @Test
    void sharedSpritePayloadsRemainExact() throws Exception {
        Path spriteRoot = repoRoot().resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/fluid"
        );
        assertEquals(STILL_SHA256, sha256(Files.readAllBytes(spriteRoot.resolve("still.png"))));
        assertEquals(FLOWING_SHA256,
            sha256(Files.readAllBytes(spriteRoot.resolve("flowing.png"))));
    }

    @Test
    void generatedLedgerReflectsExactlyTheOwnedResolutionEntries() throws Exception {
        OwnedBatch owned = deriveOwnedBatch();
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Map<String, JsonObject> found = new TreeMap<>();
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            OwnedAsset expected = owned.byKey().get(key);
            if (expected == null) {
                continue;
            }
            assertFalse(found.containsKey(key), "duplicate ledger key " + key);
            assertEquals("assets", entry.get("category").getAsString(), key);
            assertEquals(expected.legacyId(), entry.get("legacyId").getAsString(), key);
            assertEquals(1, entry.get("sourceLine").getAsInt(), key);
            assertEquals("MODERN_REPLACEMENT", entry.get("resolution").getAsString(), key);
            assertEquals(expected.targetId(), entry.get("target").getAsString(), key);
            assertEquals("D072", entry.get("decision").getAsString(), key);
            assertEquals(BATCH_ID, entry.get("reviewSource").getAsString(), key);
            Set<String> tests = strings(entry.getAsJsonArray("testEvidence"));
            assertTrue(tests.contains("CompleteFluidCatalogTest"), key);
            assertTrue(tests.contains("FluidTypeClientExtensionTest"), key);
            assertTrue(tests.contains("FluidAssetResolution053Test"), key);
            found.put(key, entry);
        }
        assertEquals(owned.byKey().keySet(), found.keySet());
    }

    private static OwnedBatch deriveOwnedBatch() throws Exception {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        JsonObject fluidCatalog = load("migration/generated/fluid-catalog.json");
        assertEquals(LEGACY_COMMIT, inventory.get("legacyCommit").getAsString());
        assertEquals(LEGACY_COMMIT, fluidCatalog.get("legacyCommit").getAsString());

        Map<String, JsonObject> inventoryByLegacyId = new HashMap<>();
        for (JsonElement element : inventory.getAsJsonObject("categories")
                .getAsJsonArray("assets")) {
            JsonObject entry = element.getAsJsonObject();
            String legacyId = entry.get("legacyId").getAsString();
            assertFalse(inventoryByLegacyId.containsKey(legacyId),
                "duplicate asset legacy id " + legacyId);
            inventoryByLegacyId.put(legacyId, entry);
        }

        TreeMap<String, JsonObject> catalogRange = new TreeMap<>();
        for (JsonElement element : fluidCatalog.getAsJsonArray("fluids")) {
            JsonObject fluid = element.getAsJsonObject();
            String id = fluid.get("id").getAsString();
            if (id.compareTo(FIRST_TARGET) < 0 || id.compareTo(LAST_TARGET) > 0) {
                continue;
            }
            assertFalse(catalogRange.containsKey(id), "duplicate catalog id " + id);
            catalogRange.put(id, fluid);
        }
        assertEquals(32, catalogRange.size());

        TreeMap<String, OwnedAsset> byKey = new TreeMap<>();
        Set<String> legacyNames = new HashSet<>();
        for (Map.Entry<String, JsonObject> catalogEntry : catalogRange.entrySet()) {
            String targetId = catalogEntry.getKey();
            JsonArray names = catalogEntry.getValue().getAsJsonArray("legacyNames");
            assertEquals(1, names.size(), targetId);
            String legacyName = names.get(0).getAsString();
            assertTrue(legacyNames.add(legacyName), "non-unique catalog join " + legacyName);
            for (String suffix : Set.of(".png", ".png.mcmeta")) {
                String legacyId = "textures/blocks/fluids/" + legacyName + suffix;
                JsonObject inventoryEntry = inventoryByLegacyId.get(legacyId);
                assertNotNull(inventoryEntry, legacyId);
                assertEquals("asset-file", inventoryEntry.get("kind").getAsString(), legacyId);
                assertEquals("UNREVIEWED",
                    inventoryEntry.get("reviewState").getAsString(), legacyId);
                JsonObject source = inventoryEntry.getAsJsonObject("source");
                assertEquals("src/main/resources/assets/gregtech/" + legacyId,
                    source.get("path").getAsString(), legacyId);
                assertEquals(1, source.get("line").getAsInt(), legacyId);
                // D165 blob contract: expected fingerprints pin the blob content.
                String rawSha = BlobDigestTestSupport.legacyBlobSha256(repoRoot(),
                    "src/main/resources/assets/gregtech/" + legacyId);
                assertEquals(rawSha, source.get("fileSha256").getAsString(), legacyId);
                String key = inventoryEntry.get("entryKey").getAsString();
                assertFalse(byKey.containsKey(key), "duplicate owned key " + key);
                byKey.put(key, new OwnedAsset(key, legacyId, targetId, rawSha));
            }
        }
        return new OwnedBatch(java.util.List.copyOf(catalogRange.keySet()), byKey);
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> values = new HashSet<>();
        for (JsonElement element : array) {
            values.add(element.getAsString());
        }
        return Set.copyOf(values);
    }

    private static JsonObject load(String relativePath) throws IOException {
        return JsonParser.parseString(Files.readString(
            repoRoot().resolve(relativePath), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot")).toAbsolutePath();
    }

    private record OwnedBatch(
        java.util.List<String> targetIds,
        TreeMap<String, OwnedAsset> byKey
    ) {}

    private record OwnedAsset(
        String sourceEntryKey,
        String legacyId,
        String targetId,
        String sourceSha256
    ) {}
}
