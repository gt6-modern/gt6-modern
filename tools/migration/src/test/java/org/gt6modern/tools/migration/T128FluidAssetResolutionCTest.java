// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks the catalog-backed shared-sprite replacements owned by 049-t128-fluid-assets-c. */
class T128FluidAssetResolutionCTest {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));
    private static final String BATCH_ID = "049-t128-fluid-assets-c";
    private static final String TASK_ID = "T128-ASSET-FLUID-RENDER-C";
    private static final String DECISION = "T128-ASSET-FLUID-RENDER-C/shared-sprite-tint";
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String LEGACY_PREFIX = "textures/blocks/fluids/";
    private static final String FIRST_TARGET = "gt6modern:enderair";
    private static final String LAST_TARGET = "gt6modern:hotheavywater";
    private static final String KEYSET_SHA256 =
        "d6f631167ac99d9459080c95770d97345d96153d4f901fa0e21a9889078a6ccb";
    private static final String BINDING_SHA256 =
        "84be2dcb7585f5afe2409665314cfc298c1b2f40caddd0445cf670f2312e92ad";
    private static final String SOURCE_MANIFEST_SHA256 =
        "43205431472c2ebe8baf80d9b01071eb72a0a6cbc1f07074653fd8af10dec516";
    private static final String STILL_SHA256 =
        "91c13c255ba9394764dcb527dee4afc606313bcc2ce6303b009a6f630d73d681";
    private static final String FLOWING_SHA256 =
        "b73d726d0f89cac7465489d7f0adccfca883857f2e01fe763350272fafe7cb21";
    private static final Set<String> EXTERNAL_KEYS = Set.of(
        "assets/textures-blocks-fluids-ethanol.png-f0e7c5720a7eeab5",
        "assets/textures-blocks-fluids-ethylene.png-d5dbbe357bb3531f",
        "assets/textures-blocks-fluids-fuel.png-ef3e20cfb4a6a162",
        "assets/textures-blocks-fluids-glass.png-69caa5de5b76b802",
        "assets/textures-blocks-fluids-glue.png-0e9a08106f9001d7",
        "assets/textures-blocks-fluids-honey.png-9e854ba9f5f560d8",
        "assets/textures-blocks-fluids-honeydew.png-035a38cad00f4282"
    );
    private static final Set<String> TEST_EVIDENCE = Set.of(
        "CompleteFluidCatalogTest",
        "FluidTypeClientExtensionTest",
        "T128FluidAssetResolutionCTest"
    );

    @Test
    void inventoryAndCatalogDeriveExactlyTheOwnedRange() throws IOException {
        List<Binding> scope = deriveScope();
        assertEquals(64, scope.size());
        assertEquals(36, scope.stream().map(Binding::modernTargetId).distinct().count());
        assertEquals(31, scope.stream().filter(binding -> !binding.metadata()).count());
        assertEquals(33, scope.stream().filter(Binding::metadata).count());
        assertEquals(FIRST_TARGET, scope.stream().map(Binding::modernTargetId)
            .min(String::compareTo).orElseThrow());
        assertEquals(LAST_TARGET, scope.stream().map(Binding::modernTargetId)
            .max(String::compareTo).orElseThrow());

        List<String> keys = scope.stream().map(Binding::sourceEntryKey).toList();
        assertEquals(keys.stream().sorted().toList(), keys);
        assertEquals(KEYSET_SHA256, sha256Lines(keys));
        assertEquals(BINDING_SHA256, sha256Lines(scope.stream()
            .map(binding -> binding.sourceEntryKey() + "\t" + binding.legacyId()
                + "\t" + binding.modernTargetId())
            .toList()));
        assertEquals(SOURCE_MANIFEST_SHA256, sha256Lines(scope.stream()
            .sorted(Comparator.comparing(Binding::legacyId))
            .map(binding -> binding.legacyId() + "\t" + binding.rawSha256())
            .toList()));
    }

    @Test
    void resolutionContainsOnlyModernReplacementsForTheOwnedBindings() throws IOException {
        List<Binding> scope = deriveScope();
        Map<String, Binding> expectedByKey = byKey(scope);
        JsonObject batch = load("migration/resolutions/049-t128-fluid-assets-c.json");
        assertEquals(BATCH_ID, batch.get("batchId").getAsString());
        assertEquals(TASK_ID, batch.get("taskId").getAsString());
        assertEquals(LEGACY_COMMIT, batch.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());

        JsonArray entries = batch.getAsJsonArray("entries");
        assertEquals(64, entries.size());
        List<String> actualOrder = new ArrayList<>();
        for (JsonElement element : entries) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            actualOrder.add(key);
            Binding expected = expectedByKey.get(key);
            assertNotNull(expected, "out-of-scope resolution " + key);
            assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString());
            assertFalse("MIGRATED".equals(row.get("resolution").getAsString()));
            assertEquals(expected.modernTargetId(), row.get("target").getAsString());
            assertEquals(DECISION, row.get("decision").getAsString());
            String evidence = row.get("evidence").getAsString();
            assertTrue(evidence.contains(expected.legacyId()), key);
            assertTrue(evidence.contains(expected.modernTargetId()), key);
            assertTrue(evidence.toLowerCase(java.util.Locale.ROOT).contains("tint"), key);
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        }
        assertEquals(actualOrder.stream().sorted().toList(), actualOrder);
    }

    @Test
    void generatedLedgerCarriesExactlyTheOwnedBindings() throws IOException {
        List<Binding> scope = deriveScope();
        Map<String, Binding> expectedByKey = byKey(scope);
        Map<String, JsonObject> actualByKey = new HashMap<>();
        for (JsonElement element : load("migration/generated/semantic-coverage-ledger.json")
                .getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            if (expectedByKey.containsKey(key)) {
                assertEquals(null, actualByKey.put(key, row), "duplicate ledger row " + key);
            }
        }
        assertEquals(expectedByKey.size(), actualByKey.size());
        for (Binding expected : scope) {
            JsonObject row = actualByKey.get(expected.sourceEntryKey());
            assertNotNull(row);
            assertEquals("assets", row.get("category").getAsString());
            assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString());
            assertEquals(expected.modernTargetId(), row.get("target").getAsString());
            assertEquals(DECISION, row.get("decision").getAsString());
            assertEquals(BATCH_ID, row.get("reviewSource").getAsString());
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        }
    }

    @Test
    void sharedModernSpritesRemainPinned() throws IOException {
        assertEquals(STILL_SHA256, sha256(Files.readAllBytes(ROOT.resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/fluid/still.png"))));
        assertEquals(FLOWING_SHA256, sha256(Files.readAllBytes(ROOT.resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/fluid/flowing.png"))));
    }

    private static List<Binding> deriveScope() throws IOException {
        Map<String, String> targetByLegacyName = uniqueCatalogLegacyNameBindings();
        JsonArray assets = load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("assets");
        List<Binding> result = new ArrayList<>();
        Set<String> externalSeen = new HashSet<>();
        for (JsonElement element : assets) {
            JsonObject row = element.getAsJsonObject();
            String sourceEntryKey = row.get("entryKey").getAsString();
            String legacyId = row.get("legacyId").getAsString();
            if (!legacyId.startsWith(LEGACY_PREFIX)) {
                continue;
            }
            String legacyName = assetLegacyName(legacyId);
            if (legacyName == null) {
                continue;
            }
            String modernTargetId = targetByLegacyName.get(legacyName);
            if (modernTargetId == null || modernTargetId.compareTo(FIRST_TARGET) < 0
                    || modernTargetId.compareTo(LAST_TARGET) > 0) {
                continue;
            }
            if (EXTERNAL_KEYS.contains(sourceEntryKey)) {
                externalSeen.add(sourceEntryKey);
                continue;
            }
            assertEquals("assets", row.get("category").getAsString());
            assertEquals("asset-file", row.get("kind").getAsString());
            assertEquals("UNREVIEWED", row.get("reviewState").getAsString());
            JsonObject source = row.getAsJsonObject("source");
            assertEquals("src/main/resources/assets/gregtech/" + legacyId,
                source.get("path").getAsString());
            assertEquals(1, source.get("line").getAsInt());
            result.add(new Binding(
                sourceEntryKey,
                legacyId,
                legacyName,
                modernTargetId,
                source.get("fileSha256").getAsString().toLowerCase(java.util.Locale.ROOT),
                legacyId.endsWith(".png.mcmeta")
            ));
        }
        assertEquals(EXTERNAL_KEYS, externalSeen);
        result.sort(Comparator.comparing(Binding::sourceEntryKey));
        return List.copyOf(result);
    }

    private static Map<String, String> uniqueCatalogLegacyNameBindings() throws IOException {
        JsonArray fluids = load("migration/generated/fluid-catalog.json").getAsJsonArray("fluids");
        Map<String, String> result = new HashMap<>();
        for (JsonElement element : fluids) {
            JsonObject fluid = element.getAsJsonObject();
            String target = fluid.get("id").getAsString();
            for (JsonElement nameElement : fluid.getAsJsonArray("legacyNames")) {
                String legacyName = nameElement.getAsString();
                assertEquals(null, result.put(legacyName, target),
                    "catalog legacy name must have exactly one modern owner: " + legacyName);
            }
        }
        return result;
    }

    private static String assetLegacyName(String legacyId) {
        String fileName = legacyId.substring(LEGACY_PREFIX.length());
        if (fileName.endsWith(".png.mcmeta")) {
            return fileName.substring(0, fileName.length() - ".png.mcmeta".length());
        }
        if (fileName.endsWith(".png")) {
            return fileName.substring(0, fileName.length() - ".png".length());
        }
        return null;
    }

    private static Map<String, Binding> byKey(List<Binding> scope) {
        Map<String, Binding> result = new HashMap<>();
        for (Binding binding : scope) {
            assertEquals(null, result.put(binding.sourceEntryKey(), binding));
        }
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

    private static String sha256Lines(List<String> lines) {
        return sha256(String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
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

    private record Binding(
        String sourceEntryKey,
        String legacyId,
        String legacyName,
        String modernTargetId,
        String rawSha256,
        boolean metadata
    ) {
    }
}
