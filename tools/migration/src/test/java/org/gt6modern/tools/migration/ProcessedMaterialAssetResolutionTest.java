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
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks resolution 040 to the 24 exact D081 processed-form texture assets. */
class ProcessedMaterialAssetResolutionTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));
    private static final String BATCH_ID = "040-t128-assets-material-processed";
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String KEYSET_SHA256 =
        "adf45339ab1c9bf5bffa60c5ee476e4c4cb4005a98a7e71ec5dc0ec9d211ef4f";
    private static final String OVERLAY_SHA256 =
        "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510";
    private static final Set<String> TEST_EVIDENCE = Set.of(
        "ProcessedMaterialAssetResolutionTest",
        "GeneratedStarterResourcesTest",
        "StarterMaterialTextureCatalogTest",
        "MaterialFormModelTest"
    );
    private static final Comparator<String> SCOPE_KEY_ORDER = Comparator.comparing(
        key -> key.replace("_overlay.png", "\u0000overlay.png")
    );
    private static final List<Family> FAMILIES = List.of(
        new Family("COPPER", "copper", "copper"),
        new Family("METALLIC", "metallic", "iron"),
        new Family("SHINY", "shiny", "gold")
    );
    private static final List<Form> FORMS = List.of(
        new Form("crushedCentrifuged", "crushed_centrifuged",
            "1331649cbf52d61b292bedb7b36859a0f73b2c357ff9b9d119956c49b0e49a39"),
        new Form("crushedCentrifugedTiny", "crushed_centrifuged_tiny",
            "f80c666be49cab3ef9f905080303c0b9c79816365307db7f4a227f343bf1e714"),
        new Form("crushedPurified", "crushed_purified",
            "2604562599b074fb556ae25c4452894815f43815a550eb8b7873cb07709a2614"),
        new Form("crushedPurifiedTiny", "crushed_purified_tiny",
            "e34207b9c264c1226cf9f0b2c3e65d01fb61c84dd01104605420308fd6bed70e")
    );
    private static final Map<String, ExpectedAsset> EXPECTED_BY_LEGACY_ID =
        expectedAssets();

    @Test
    void semanticLedgerScopeIsExactlyTheClaimedSortedTwentyFourKeySet() throws IOException {
        List<JsonObject> owned = ownedCoverage();
        assertEquals(24, EXPECTED_BY_LEGACY_ID.size());
        assertEquals(24, owned.size());

        Set<String> actualLegacyIds = new HashSet<>();
        List<String> keys = new ArrayList<>();
        for (JsonObject row : owned) {
            String legacyId = row.get("legacyId").getAsString();
            ExpectedAsset expected = EXPECTED_BY_LEGACY_ID.get(legacyId);
            assertNotNull(expected, "out-of-scope inventory asset " + legacyId);
            assertTrue(actualLegacyIds.add(legacyId), "duplicate inventory asset " + legacyId);
            assertEquals("assets", row.get("category").getAsString());
            assertEquals(1, row.get("sourceLine").getAsInt());
            assertEquals("src/main/resources/assets/gregtech/" + legacyId,
                row.get("sourcePath").getAsString());
            keys.add(row.get("sourceEntryKey").getAsString());
        }
        assertEquals(EXPECTED_BY_LEGACY_ID.keySet(), actualLegacyIds);

        assertEquals(KEYSET_SHA256,
            sha256(String.join("\n", keys).getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void everyPinnedAndModernPngMatchesItsLockedDigestAndGeneratedModelLayer()
            throws IOException {
        Map<String, JsonObject> inventoryByLegacyId = new HashMap<>();
        for (JsonObject row : ownedInventory()) {
            inventoryByLegacyId.put(row.get("legacyId").getAsString(), row);
        }
        assertEquals(24, inventoryByLegacyId.size());

        for (ExpectedAsset expected : EXPECTED_BY_LEGACY_ID.values()) {
            Path legacy = ROOT.resolve(
                "legacy-reference/src/main/resources/assets/gregtech"
            ).resolve(expected.legacyId());
            Path modern = ROOT.resolve(
                "neoforge/src/main/resources/assets/gt6modern"
            ).resolve(expected.modernFile());
            assertTrue(Files.isRegularFile(legacy), "missing pinned asset " + expected.legacyId());
            assertTrue(Files.isRegularFile(modern), "missing modern asset " + expected.modernFile());

            byte[] legacyBytes = Files.readAllBytes(legacy);
            byte[] modernBytes = Files.readAllBytes(modern);
            assertArrayEquals(legacyBytes, modernBytes, expected.modernFile());
            assertEquals(expected.sha256(), sha256(legacyBytes), expected.legacyId());
            assertEquals(expected.sha256(), sha256(modernBytes), expected.modernFile());
            assertEquals(expected.sha256(), inventoryByLegacyId.get(expected.legacyId())
                .getAsJsonObject("source").get("fileSha256").getAsString());
        }

        for (Family family : FAMILIES) {
            for (Form form : FORMS) {
                JsonObject model = load(
                    "neoforge/src/generated/resources/assets/gt6modern/models/item/"
                        + family.representativeMaterial() + "_" + form.modern() + ".json"
                );
                assertEquals("neoforge:item_layers", model.get("loader").getAsString());
                JsonObject textures = model.getAsJsonObject("textures");
                String presentation = "gt6modern:item/material_family/" + family.modern()
                    + "/" + form.legacy().toLowerCase(java.util.Locale.ROOT);
                assertEquals(presentation,
                    textures.get("layer0").getAsString());
                assertEquals(presentation + "_overlay",
                    textures.get("layer1").getAsString());
            }
        }
    }

    @Test
    void resolution040AndGeneratedLedgerResolveOnlyTheProvenAssets() throws IOException {
        JsonObject batch = load("migration/resolutions/040-t128-assets-material-processed.json");
        assertEquals(1, batch.get("schemaVersion").getAsInt());
        assertEquals(BATCH_ID, batch.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, batch.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals(24, batch.get("scopeEntryCount").getAsInt());
        assertEquals(24, batch.get("terminalEntryCount").getAsInt());
        assertEquals(KEYSET_SHA256, batch.get("scopeKeysetSha256").getAsString());

        Map<String, ExpectedAsset> expectedByKey = expectedByKey();
        JsonArray entries = batch.getAsJsonArray("entries");
        assertEquals(24, entries.size());
        List<String> actualOrder = new ArrayList<>();
        for (JsonElement element : entries) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            actualOrder.add(key);
            ExpectedAsset expected = expectedByKey.get(key);
            assertNotNull(expected, "out-of-scope resolution " + key);
            assertEquals("MIGRATED", row.get("resolution").getAsString());
            assertEquals(expected.target(), row.get("target").getAsString());
            assertEquals("D081", row.get("decision").getAsString());
            String evidence = row.get("evidence").getAsString();
            assertTrue(evidence.contains(expected.legacyId()), evidence);
            assertTrue(evidence.contains(expected.target()), evidence);
            assertTrue(evidence.contains("SHA-256"), evidence);
            assertTrue(evidence.contains("layered item-model"), evidence);
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        }
        assertEquals(ownedCoverage().stream()
                .map(row -> row.get("sourceEntryKey").getAsString()).toList(),
            actualOrder, "resolution entries must stay in semantic-ledger key order");

        Map<String, JsonObject> ledgerByKey = new HashMap<>();
        for (JsonElement element : load(
                "migration/generated/semantic-coverage-ledger.json"
            ).getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            if (expectedByKey.containsKey(key)) {
                assertEquals(null, ledgerByKey.put(key, row), "duplicate ledger key " + key);
            }
        }
        assertEquals(24, ledgerByKey.size());
        for (Map.Entry<String, ExpectedAsset> entry : expectedByKey.entrySet()) {
            JsonObject row = ledgerByKey.get(entry.getKey());
            assertNotNull(row);
            assertEquals("MIGRATED", row.get("resolution").getAsString());
            assertEquals(entry.getValue().target(), row.get("target").getAsString());
            assertEquals("D081", row.get("decision").getAsString());
            assertEquals(BATCH_ID, row.get("reviewSource").getAsString());
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        }
    }

    private static List<JsonObject> ownedInventory() throws IOException {
        List<JsonObject> owned = new ArrayList<>();
        for (JsonElement element : load(
                "migration/generated/legacy-inventory.json"
            ).getAsJsonObject("categories").getAsJsonArray("assets")) {
            JsonObject row = element.getAsJsonObject();
            if (EXPECTED_BY_LEGACY_ID.containsKey(row.get("legacyId").getAsString())) {
                owned.add(row);
            }
        }
        owned.sort(Comparator.comparing(row -> row.get("entryKey").getAsString()));
        return owned;
    }

    private static List<JsonObject> ownedCoverage() throws IOException {
        List<JsonObject> owned = new ArrayList<>();
        for (JsonElement element : load(
                "migration/generated/semantic-coverage-ledger.json"
            ).getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (EXPECTED_BY_LEGACY_ID.containsKey(row.get("legacyId").getAsString())) {
                owned.add(row);
            }
        }
        owned.sort(Comparator.comparing(
            row -> row.get("sourceEntryKey").getAsString(), SCOPE_KEY_ORDER
        ));
        return owned;
    }

    private static Map<String, ExpectedAsset> expectedByKey() throws IOException {
        Map<String, ExpectedAsset> result = new HashMap<>();
        for (JsonObject row : ownedCoverage()) {
            String legacyId = row.get("legacyId").getAsString();
            assertEquals(null, result.put(
                row.get("sourceEntryKey").getAsString(),
                EXPECTED_BY_LEGACY_ID.get(legacyId)
            ));
        }
        return result;
    }

    private static Map<String, ExpectedAsset> expectedAssets() {
        Map<String, ExpectedAsset> result = new LinkedHashMap<>();
        for (Family family : FAMILIES) {
            for (Form form : FORMS) {
                addExpected(result, family, form, false);
                addExpected(result, family, form, true);
            }
        }
        return java.util.Collections.unmodifiableMap(result);
    }

    private static void addExpected(
        Map<String, ExpectedAsset> result,
        Family family,
        Form form,
        boolean overlay
    ) {
        String legacyId = "textures/items/materialicons/" + family.legacy() + "/"
            + form.legacy() + (overlay ? "_OVERLAY" : "") + ".png";
        String modernTexture = "item/material/" + family.modern() + "/"
            + form.modern() + (overlay ? "_overlay" : "");
        ExpectedAsset expected = new ExpectedAsset(
            legacyId,
            "textures/" + modernTexture + ".png",
            "assets/gt6modern/textures/" + modernTexture + ".png",
            overlay ? OVERLAY_SHA256 : form.baseSha256()
        );
        assertEquals(null, result.put(legacyId, expected), "duplicate expected asset");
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
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(bytes)
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError("SHA-256 is required by Java 21", exception);
        }
    }

    private record Family(
        String legacy,
        String modern,
        String representativeMaterial
    ) {
    }

    private record Form(
        String legacy,
        String modern,
        String baseSha256
    ) {
    }

    private record ExpectedAsset(
        String legacyId,
        String modernFile,
        String target,
        String sha256
    ) {
    }
}
