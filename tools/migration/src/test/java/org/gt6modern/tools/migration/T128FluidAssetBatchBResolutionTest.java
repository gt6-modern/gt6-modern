// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Locks resolution 048 to the batch-B legacy fluid assets whose per-fluid
 * pixels/animation metadata are replaced by the modern shared sprites and
 * catalog tint. This deliberately does not claim byte-for-byte migration.
 */
class T128FluidAssetBatchBResolutionTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String BATCH_ID = "048-t128-fluid-assets-b";
    private static final String DECISION = "D072";
    private static final String FIRST_TARGET = "binnie_rumdark";
    private static final String LAST_TARGET = "elderberrysmoothie";
    private static final String KEYSET_SHA256 =
        "ae04397b73cf4975aeb5aff2ce57e20a3ee23147e1332fbc60225434386e6140";
    private static final String BINDING_SHA256 =
        "27258645096f2273b28045135b4dfea9eefb02446c823fe532933ec7e38316c3";
    private static final String SOURCE_MANIFEST_SHA256 =
        "c7eb0813fdcb7fd19e0b207637940131d30145bcb0fb670dbe7ff900a3624643";
    private static final String STILL_SHA256 =
        "91c13c255ba9394764dcb527dee4afc606313bcc2ce6303b009a6f630d73d681";
    private static final String FLOWING_SHA256 =
        "b73d726d0f89cac7465489d7f0adccfca883857f2e01fe763350272fafe7cb21";
    private static final Set<String> TEST_EVIDENCE = Set.of(
        "T128FluidAssetBatchBResolutionTest",
        "CompleteFluidCatalogTest",
        "FluidTypeClientExtensionTest"
    );

    /** Exact asset keys already owned by external resolution 012. */
    private static final Set<String> EXTERNAL_012_KEYS = Set.of(
        "assets/textures-blocks-fluids-aerotheum.png-1db6cdd901719b62",
        "assets/textures-blocks-fluids-biomass.png-07033b0197aa3e4f",
        "assets/textures-blocks-fluids-blaze.png-6b6046aef67c0ba4",
        "assets/textures-blocks-fluids-butane.png-3fec8d8991b04279",
        "assets/textures-blocks-fluids-concrete.png-d8254adafcc7842c",
        "assets/textures-blocks-fluids-creosote.png-608dc085fac1b2ef",
        "assets/textures-blocks-fluids-cryotheum.png-3737237ad53fc096",
        "assets/textures-blocks-fluids-diesel.png-80b00189b80b0c6e",
        "assets/textures-blocks-fluids-ethanol.png-f0e7c5720a7eeab5",
        "assets/textures-blocks-fluids-ethylene.png-d5dbbe357bb3531f",
        "assets/textures-blocks-fluids-fuel.png-ef3e20cfb4a6a162",
        "assets/textures-blocks-fluids-glass.png-69caa5de5b76b802",
        "assets/textures-blocks-fluids-glue.png-0e9a08106f9001d7",
        "assets/textures-blocks-fluids-helium-3.png-3c7e41099fd73468",
        "assets/textures-blocks-fluids-honey.png-9e854ba9f5f560d8",
        "assets/textures-blocks-fluids-honeydew.png-035a38cad00f4282",
        "assets/textures-blocks-fluids-ice.png-449b8ddf8907d440",
        "assets/textures-blocks-fluids-indigo.png-58fcefcba50b19f5",
        "assets/textures-blocks-fluids-kerosine.png-e29f3e113d59bd2f",
        "assets/textures-blocks-fluids-latex.png-296714a426a656e4",
        "assets/textures-blocks-fluids-lithium.png-2890087aadea9b58",
        "assets/textures-blocks-fluids-lubricant.png-f7e8f22433ba6fcf",
        "assets/textures-blocks-fluids-mercury.png-e2bde5e224c32f7d",
        "assets/textures-blocks-fluids-milk.png-938ddba11d1a8807",
        "assets/textures-blocks-fluids-oil.png-e0c7ab44b18dcc39",
        "assets/textures-blocks-fluids-petrol.png-b493b9768da3c7d4",
        "assets/textures-blocks-fluids-petrotheum.png-f8b15866a8197feb",
        "assets/textures-blocks-fluids-plastic.png-efbe9d122cfeee92",
        "assets/textures-blocks-fluids-propane.png-b62805e57f5f9e9a",
        "assets/textures-blocks-fluids-propylene.png-43c41a5c5251fddc",
        "assets/textures-blocks-fluids-pyrotheum.png-8303ff0ba0a6f5e5",
        "assets/textures-blocks-fluids-steam.png-4292ce1b261d05db",
        "assets/textures-blocks-fluids-tea.png-4c1e1e380b1f26e7"
    );

    /** Exact fluid asset keys with no unique catalog-name join. */
    private static final Set<String> UNJOINABLE_KEYS = Set.of(
        "assets/textures-blocks-fluids-cfoam.png-7c3497d274b3e25c",
        "assets/textures-blocks-fluids-cfoam.png.mcmeta-862cd032651e9351",
        "assets/textures-blocks-fluids-dyes.chemical.png-176285f6304a07ca",
        "assets/textures-blocks-fluids-dyes.chemical.png.mcmeta-c1f8fae722610ad5",
        "assets/textures-blocks-fluids-dyes.flower.png-b930e96e4915649d",
        "assets/textures-blocks-fluids-dyes.flower.png.mcmeta-fb5696a253b761c4",
        "assets/textures-blocks-fluids-dyes.water.png-b2242fb9497aadfd",
        "assets/textures-blocks-fluids-dyes.water.png.mcmeta-d09cf993d486b0a1",
        "assets/textures-blocks-fluids-lithium.png.mcmeta-bbb7ff912c9d1e2e",
        "assets/textures-blocks-fluids-potion.png-ebf6d5290aaf2159",
        "assets/textures-blocks-fluids-potion.png.mcmeta-c4fa41223bdb541f",
        "assets/textures-blocks-fluids-potion.saltywater.png-07ed71088ac4dafc",
        "assets/textures-blocks-fluids-potion.saltywater.png.mcmeta-da86674f09670c51"
    );

    @Test
    void inventorySelectionHasExactPinnedKeysBindingsAndRawSourceManifest() throws Exception {
        List<AssetBinding> assets = expectedAssets();
        assertEquals(63, assets.size());
        assertEquals(29, assets.stream().filter(AssetBinding::isPng).count());
        assertEquals(34, assets.stream().filter(AssetBinding::isMcmeta).count());
        assertEquals(35, assets.stream().map(AssetBinding::modernTargetId).distinct().count());

        String keyset = assets.stream().map(AssetBinding::sourceEntryKey)
            .collect(Collectors.joining("\n"));
        assertEquals(KEYSET_SHA256, sha256(keyset.getBytes(StandardCharsets.UTF_8)));

        String bindings = assets.stream()
            .map(asset -> asset.sourceEntryKey() + "\t" + asset.legacyId()
                + "\t" + asset.modernTargetId())
            .collect(Collectors.joining("\n"));
        assertEquals(BINDING_SHA256, sha256(bindings.getBytes(StandardCharsets.UTF_8)));

        List<AssetBinding> sourceOrder = assets.stream()
            .sorted(Comparator.comparing(AssetBinding::legacyId))
            .toList();
        List<String> sourceManifest = new ArrayList<>();
        for (AssetBinding asset : sourceOrder) {
            Path source = ROOT.resolve("legacy-reference").resolve(asset.sourcePath());
            assertTrue(Files.isRegularFile(source), "missing pinned source " + asset.legacyId());
            // D165 blob contract: expected fingerprints pin the blob content.
            String rawSha256 = BlobDigestTestSupport.legacyBlobSha256(ROOT, asset.sourcePath());
            assertEquals(asset.inventorySha256(), rawSha256, asset.legacyId());
            sourceManifest.add(asset.legacyId() + "\t" + rawSha256);
        }
        assertEquals(SOURCE_MANIFEST_SHA256,
            sha256(String.join("\n", sourceManifest).getBytes(StandardCharsets.UTF_8)));

        Set<String> selectedKeys = assets.stream().map(AssetBinding::sourceEntryKey)
            .collect(Collectors.toSet());
        assertTrue(java.util.Collections.disjoint(selectedKeys, EXTERNAL_012_KEYS));
        assertTrue(java.util.Collections.disjoint(selectedKeys, UNJOINABLE_KEYS));
    }

    @Test
    void resolution048ContainsOnlyModernReplacementBindings() throws Exception {
        List<AssetBinding> assets = expectedAssets();
        Map<String, AssetBinding> expectedByKey = assets.stream().collect(
            Collectors.toUnmodifiableMap(AssetBinding::sourceEntryKey, asset -> asset)
        );
        JsonObject batch = load("migration/resolutions/048-t128-fluid-assets-b.json");
        assertEquals(1, batch.get("schemaVersion").getAsInt());
        assertEquals(BATCH_ID, batch.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, batch.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals(63, batch.get("scopeEntryCount").getAsInt());
        assertEquals(63, batch.get("terminalEntryCount").getAsInt());
        assertEquals(35, batch.get("modernTargetCount").getAsInt());

        List<String> actualOrder = new ArrayList<>();
        Set<String> found = new HashSet<>();
        for (JsonElement element : batch.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            actualOrder.add(key);
            AssetBinding expected = expectedByKey.get(key);
            assertNotNull(expected, "out-of-scope resolution " + key);
            assertTrue(found.add(key), "duplicate resolution " + key);
            assertEquals("MODERN_REPLACEMENT", entry.get("resolution").getAsString(), key);
            assertFalse("MIGRATED".equals(entry.get("resolution").getAsString()), key);
            assertEquals(expected.modernTargetId(), entry.get("target").getAsString(), key);
            assertEquals(DECISION, entry.get("decision").getAsString(), key);
            String evidence = entry.get("evidence").getAsString();
            assertTrue(evidence.contains(expected.legacyId()), key);
            assertTrue(evidence.contains(expected.inventorySha256()), key);
            assertTrue(evidence.contains(expected.modernTargetId()), key);
            assertTrue(evidence.contains("not copied as a per-fluid modern texture"), key);
            assertTrue(evidence.contains("modern platform representation replacement"), key);
            assertEquals(TEST_EVIDENCE, strings(entry.getAsJsonArray("testEvidence")));
        }
        assertEquals(expectedByKey.keySet(), found);
        assertEquals(actualOrder.stream().sorted().toList(), actualOrder,
            "resolution entries must remain sourceEntryKey-sorted");
    }

    @Test
    void sharedSpritesStayPinnedWhileEverySelectedTargetHasOneCatalogJoin() throws Exception {
        assertEquals(STILL_SHA256, sha256(Files.readAllBytes(ROOT.resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/fluid/still.png"))));
        assertEquals(FLOWING_SHA256, sha256(Files.readAllBytes(ROOT.resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/fluid/flowing.png"))));

        Map<String, String> targetsByLegacyName = uniqueTargetsByLegacyName();
        for (AssetBinding asset : expectedAssets()) {
            assertEquals(asset.modernTargetId(), targetsByLegacyName.get(asset.legacyName()),
                "catalog join drifted for " + asset.legacyId());
        }
    }

    @Test
    void generatedLedgerCarriesOnlyTheOwnedMappingsAndSummaryIsDerived() throws Exception {
        List<AssetBinding> assets = expectedAssets();
        Map<String, AssetBinding> expectedByKey = assets.stream().collect(
            Collectors.toUnmodifiableMap(AssetBinding::sourceEntryKey, asset -> asset)
        );
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Map<String, JsonObject> found = new HashMap<>();
        Map<String, Integer> assetCounts = new TreeMap<>();
        int assetInventory = 0;
        int assetTerminal = 0;
        int assetPartial = 0;
        int assetUnreviewed = 0;
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if ("assets".equals(entry.get("category").getAsString())) {
                assetInventory++;
                String resolution = entry.get("resolution").getAsString();
                assetCounts.merge(resolution, 1, Integer::sum);
                if ("UNREVIEWED".equals(resolution)) {
                    assetUnreviewed++;
                } else if ("PARTIALLY_MIGRATED".equals(resolution)) {
                    assetPartial++;
                } else {
                    assetTerminal++;
                }
            }
            String key = entry.get("sourceEntryKey").getAsString();
            AssetBinding expected = expectedByKey.get(key);
            if (expected == null) {
                continue;
            }
            assertNull(found.put(key, entry), "duplicate ledger row " + key);
            assertEquals("assets", entry.get("category").getAsString(), key);
            assertEquals(expected.legacyId(), entry.get("legacyId").getAsString(), key);
            assertEquals("MODERN_REPLACEMENT", entry.get("resolution").getAsString(), key);
            assertEquals(expected.modernTargetId(), entry.get("target").getAsString(), key);
            assertEquals(DECISION, entry.get("decision").getAsString(), key);
            assertEquals(BATCH_ID, entry.get("reviewSource").getAsString(), key);
            assertEquals(TEST_EVIDENCE, strings(entry.getAsJsonArray("testEvidence")), key);
        }
        assertEquals(expectedByKey.keySet(), found.keySet());

        JsonObject summary = load("migration/generated/semantic-coverage-summary.json")
            .getAsJsonObject("categories").getAsJsonObject("assets");
        assertEquals(assetInventory, summary.get("inventory").getAsInt());
        assertEquals(assetTerminal, summary.get("terminal").getAsInt());
        assertEquals(assetPartial, summary.get("partiallyMigrated").getAsInt());
        assertEquals(assetUnreviewed, summary.get("unreviewed").getAsInt());
        JsonObject resolutionCounts = summary.getAsJsonObject("resolutionCounts");
        for (String resolution : resolutionCounts.keySet()) {
            assertEquals(assetCounts.getOrDefault(resolution, 0),
                resolutionCounts.get(resolution).getAsInt(), resolution);
        }
    }

    private static List<AssetBinding> expectedAssets() throws IOException {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        assertEquals(LEGACY_COMMIT, inventory.get("legacyCommit").getAsString());
        Map<String, String> targetsByLegacyName = uniqueTargetsByLegacyName();
        Map<String, JsonObject> allFluidAssets = new LinkedHashMap<>();
        List<AssetBinding> result = new ArrayList<>();
        for (JsonElement element : inventory.getAsJsonObject("categories")
                .getAsJsonArray("assets")) {
            JsonObject entry = element.getAsJsonObject();
            String legacyId = entry.get("legacyId").getAsString();
            if (!legacyId.startsWith("textures/blocks/fluids/")) {
                continue;
            }
            String key = entry.get("entryKey").getAsString();
            assertNull(allFluidAssets.put(key, entry), "duplicate inventory key " + key);
            if (EXTERNAL_012_KEYS.contains(key) || UNJOINABLE_KEYS.contains(key)) {
                continue;
            }
            String legacyName = legacyName(entry.get("label").getAsString());
            if (legacyName == null) {
                continue;
            }
            String target = targetsByLegacyName.get(legacyName);
            if (target == null || !inTargetRange(target)) {
                continue;
            }
            JsonObject source = entry.getAsJsonObject("source");
            assertEquals("assets", entry.get("category").getAsString());
            assertEquals("asset-file", entry.get("kind").getAsString());
            assertEquals("UNREVIEWED", entry.get("reviewState").getAsString());
            assertEquals(1, source.get("line").getAsInt());
            result.add(new AssetBinding(
                key,
                legacyId,
                legacyName,
                source.get("path").getAsString(),
                source.get("fileSha256").getAsString().toLowerCase(java.util.Locale.ROOT),
                target
            ));
        }
        assertTrue(allFluidAssets.keySet().containsAll(EXTERNAL_012_KEYS));
        assertTrue(allFluidAssets.keySet().containsAll(UNJOINABLE_KEYS));
        result.sort(Comparator.comparing(AssetBinding::sourceEntryKey));
        return List.copyOf(result);
    }

    private static Map<String, String> uniqueTargetsByLegacyName() throws IOException {
        JsonObject catalog = load("migration/generated/fluid-catalog.json");
        assertEquals(LEGACY_COMMIT, catalog.get("legacyCommit").getAsString());
        Map<String, String> result = new HashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("fluids")) {
            JsonObject fluid = element.getAsJsonObject();
            String id = fluid.get("id").getAsString();
            for (JsonElement nameElement : fluid.getAsJsonArray("legacyNames")) {
                String name = nameElement.getAsString();
                assertNull(result.putIfAbsent(name, id), "non-unique catalog join " + name);
            }
        }
        return Map.copyOf(result);
    }

    private static boolean inTargetRange(String target) {
        int colon = target.indexOf(':');
        assertTrue(colon > 0, "non-namespaced target " + target);
        String path = target.substring(colon + 1);
        return path.compareTo(FIRST_TARGET) >= 0 && path.compareTo(LAST_TARGET) <= 0;
    }

    private static String legacyName(String label) {
        if (label.endsWith(".png.mcmeta")) {
            return label.substring(0, label.length() - ".png.mcmeta".length());
        }
        if (label.endsWith(".png")) {
            return label.substring(0, label.length() - ".png".length());
        }
        return null;
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> values = new HashSet<>();
        array.forEach(element -> values.add(element.getAsString()));
        return Set.copyOf(values);
    }

    private static JsonObject load(String relativePath) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relativePath), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private record AssetBinding(
        String sourceEntryKey,
        String legacyId,
        String legacyName,
        String sourcePath,
        String inventorySha256,
        String modernTargetId
    ) {
        boolean isPng() {
            return legacyId.endsWith(".png");
        }

        boolean isMcmeta() {
            return legacyId.endsWith(".png.mcmeta");
        }
    }
}
