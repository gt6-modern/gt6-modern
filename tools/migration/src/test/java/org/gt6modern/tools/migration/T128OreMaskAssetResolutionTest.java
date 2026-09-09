// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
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
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks resolution 042 to three byte-identical, production-used ore masks. */
class T128OreMaskAssetResolutionTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));
    private static final String KEYSET_SHA256 =
        "e896b1d6e7b8840cfe0d0815f353502f215e89f6daa73bb11e3ee21ca067a648";
    private static final String DECISION = "D058";
    private static final Set<String> TEST_EVIDENCE = Set.of(
        "T128OreMaskAssetResolutionTest",
        "GeneratedStarterResourcesTest",
        "StarterMaterialTextureCatalogTest"
    );

    private static final List<Mask> MASKS = List.of(
        new Mask(
            "assets/textures-blocks-materialicons-copper-ore.png-8242aa47f1ca9487",
            "textures/blocks/materialicons/COPPER/ore.png",
            "src/main/resources/assets/gregtech/textures/blocks/materialicons/COPPER/ore.png",
            "assets/gt6modern/textures/block/material/copper/ore.png",
            "gt6modern:block/material/copper/ore",
            "copper",
            "406b03465bbf84a9fb1d1be0a0aa750d11572e5e72e44eed466f8b6906c57081",
            200
        ),
        new Mask(
            "assets/textures-blocks-materialicons-metallic-ore.png-2242fc3ac1e00fc4",
            "textures/blocks/materialicons/METALLIC/ore.png",
            "src/main/resources/assets/gregtech/textures/blocks/materialicons/METALLIC/ore.png",
            "assets/gt6modern/textures/block/material/metallic/ore.png",
            "gt6modern:block/material/metallic/ore",
            "iron",
            "406b03465bbf84a9fb1d1be0a0aa750d11572e5e72e44eed466f8b6906c57081",
            200
        ),
        new Mask(
            "assets/textures-blocks-materialicons-shiny-ore.png-93715c9b713c1e20",
            "textures/blocks/materialicons/SHINY/ore.png",
            "src/main/resources/assets/gregtech/textures/blocks/materialicons/SHINY/ore.png",
            "assets/gt6modern/textures/block/material/shiny/ore.png",
            "gt6modern:block/material/shiny/ore",
            "gold",
            "95322b721304c5b4bd9798bb61461aef7a2e1e95c0f1b9f75396368af9c6412c",
            209
        )
    );

    @Test
    void pinnedInventoryContainsExactlyTheClaimedOreMaskMetadata() throws IOException {
        JsonArray assets = load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("assets");
        Map<String, JsonObject> byKey = new HashMap<>();
        Set<String> expectedKeys = new HashSet<>();
        MASKS.forEach(mask -> expectedKeys.add(mask.sourceEntryKey()));
        for (JsonElement element : assets) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("entryKey").getAsString();
            if (expectedKeys.contains(key)) {
                assertEquals(null, byKey.put(key, row), "duplicate inventory key");
            }
        }

        assertEquals(3, byKey.size());
        for (Mask expected : MASKS) {
            JsonObject actual = byKey.get(expected.sourceEntryKey());
            assertNotNull(actual, "missing inventory row " + expected.sourceEntryKey());
            assertEquals("assets", actual.get("category").getAsString());
            assertEquals("asset-file", actual.get("kind").getAsString());
            assertEquals(expected.legacyId(), actual.get("legacyId").getAsString());
            assertEquals("UNREVIEWED", actual.get("reviewState").getAsString());
            JsonObject source = actual.getAsJsonObject("source");
            assertEquals(expected.sourcePath(), source.get("path").getAsString());
            assertEquals(1, source.get("line").getAsInt());
            assertEquals(expected.sha256(), source.get("fileSha256").getAsString());
        }
    }

    @Test
    void pinnedAndModernOreMasksAreExactLockedCopies() throws IOException {
        for (Mask mask : MASKS) {
            Path legacy = ROOT.resolve("legacy-reference").resolve(mask.sourcePath());
            Path modern = modernTexturePath(mask.target());
            byte[] legacyBytes = Files.readAllBytes(legacy);
            byte[] modernBytes = Files.readAllBytes(modern);
            assertEquals(mask.byteCount(), legacyBytes.length, "legacy byte count drift");
            assertEquals(mask.byteCount(), modernBytes.length, "modern byte count drift");
            assertEquals(mask.sha256(), sha256(legacyBytes), "legacy SHA-256 drift");
            assertEquals(mask.sha256(), sha256(modernBytes), "modern SHA-256 drift");
            assertEquals(-1L, Files.mismatch(legacy, modern), "legacy/modern bytes differ");
        }
    }

    @Test
    void generatedStoneAndDeepslateModelsUseEachExactOreMaskTarget() throws IOException {
        for (Mask mask : MASKS) {
            assertHostAwareModel(mask, mask.modelMaterial() + "_ore", "minecraft:block/stone");
            assertHostAwareModel(
                mask,
                "deepslate_" + mask.modelMaterial() + "_ore",
                "minecraft:block/deepslate"
            );
        }
    }

    @Test
    void resolution042AndGeneratedLedgerCloseOnlyTheThreeProvenMasks() throws IOException {
        JsonObject batch = load("migration/resolutions/042-t128-assets-ore-masks.json");
        assertEquals("042-t128-assets-ore-masks", batch.get("batchId").getAsString());
        assertEquals(
            "3703e40308c8c030763fd6297dea8b210d2a77b1",
            batch.get("legacyCommit").getAsString()
        );
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals(3, batch.get("scopeEntryCount").getAsInt());
        assertEquals(3, batch.get("terminalEntryCount").getAsInt());

        JsonArray resolutionEntries = batch.getAsJsonArray("entries");
        assertEquals(3, resolutionEntries.size());
        List<String> actualOrder = new ArrayList<>();
        Map<String, Mask> byKey = new HashMap<>();
        MASKS.forEach(mask -> byKey.put(mask.sourceEntryKey(), mask));
        for (JsonElement element : resolutionEntries) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            actualOrder.add(key);
            Mask expected = byKey.get(key);
            assertNotNull(expected, "out-of-scope resolution " + key);
            assertResolution(row, expected, false);
        }
        assertEquals(actualOrder.stream().sorted().toList(), actualOrder);

        JsonArray ledgerEntries = load("migration/generated/semantic-coverage-ledger.json")
            .getAsJsonArray("entries");
        Map<String, JsonObject> ledgerByKey = new HashMap<>();
        for (JsonElement element : ledgerEntries) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            if (byKey.containsKey(key)) {
                assertEquals(null, ledgerByKey.put(key, row), "duplicate ledger key");
            }
        }
        assertEquals(3, ledgerByKey.size());
        List<String> semanticLedgerKeys = ledgerByKey.keySet().stream().sorted().toList();
        assertEquals(
            KEYSET_SHA256,
            sha256(String.join("\n", semanticLedgerKeys).getBytes(StandardCharsets.UTF_8)),
            "semantic-coverage-ledger sourceEntryKey set drift"
        );
        for (Mask expected : MASKS) {
            JsonObject row = ledgerByKey.get(expected.sourceEntryKey());
            assertNotNull(row);
            assertResolution(row, expected, true);
        }
    }

    private static void assertResolution(JsonObject row, Mask expected, boolean generated) {
        assertEquals("MIGRATED", row.get("resolution").getAsString());
        assertEquals(expected.target(), row.get("target").getAsString());
        assertEquals(DECISION, row.get("decision").getAsString());
        assertTrue(row.get("evidence").getAsString().contains(expected.sha256()));
        assertTrue(row.get("evidence").getAsString().contains("host-aware Stone and Deepslate"));
        assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        if (generated) {
            assertEquals("042-t128-assets-ore-masks", row.get("reviewSource").getAsString());
        }
    }

    private static void assertHostAwareModel(Mask mask, String modelName, String host)
            throws IOException {
        JsonObject model = load(
            "neoforge/src/generated/resources/assets/gt6modern/models/block/"
                + modelName + ".json"
        );
        JsonObject textures = model.getAsJsonObject("textures");
        assertEquals(host, textures.get("host").getAsString());
        assertEquals(
            mask.modelTexture().replace("block/material/", "block/material_family/"),
            textures.get("ore").getAsString()
        );
        JsonArray elements = model.getAsJsonArray("elements");
        assertEquals(2, elements.size());
        JsonObject oreFaces = elements.get(1).getAsJsonObject().getAsJsonObject("faces");
        assertEquals(6, oreFaces.size());
        for (String face : List.of("down", "east", "north", "south", "up", "west")) {
            JsonObject value = oreFaces.getAsJsonObject(face);
            assertEquals("#ore", value.get("texture").getAsString());
            assertTrue(value.has("neoforge_data"), "ore layer must retain material tint");
        }
    }

    private static Path modernTexturePath(String target) {
        return ROOT.resolve("neoforge/src/main/resources").resolve(target);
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
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError("SHA-256 is required by the JRE", exception);
        }
    }

    private record Mask(
        String sourceEntryKey,
        String legacyId,
        String sourcePath,
        String target,
        String modelTexture,
        String modelMaterial,
        String sha256,
        int byteCount
    ) {
    }
}
