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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Locks resolution 052 to the exact legacy fluid-asset range whose obsolete
 * per-fluid sprites are replaced by catalog tint over the shared modern sprites.
 */
class T128FluidAssetResolutionFTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));
    private static final String BATCH_ID = "052-t128-fluid-assets-f";
    private static final String DECISION =
        "T128-ASSET-FLUID-RENDER-F/shared-sprite-and-catalog-tint";
    private static final String FIRST_TARGET = "gt6modern:pomegranatejuice";
    private static final String LAST_TARGET = "gt6modern:potion_health";
    private static final String KEYSET_SHA256 =
        "31ff7f922984afad740e394149f8eefb5f2c21bd46eb94e3c52ce4a6be29f013";
    private static final String BINDING_SHA256 =
        "4c32b90d32efb1d3150ba9e5d4d62188cf75af4ea4aa73e404a3a35dae0115e7";
    private static final String SOURCE_MANIFEST_SHA256 =
        "b21a12bcd05761e4a7834f1ef43a39c6cac7c5cc5a47f4983fd9d083a8e47668";
    private static final String STILL_SHA256 =
        "91c13c255ba9394764dcb527dee4afc606313bcc2ce6303b009a6f630d73d681";
    private static final String FLOWING_SHA256 =
        "b73d726d0f89cac7465489d7f0adccfca883857f2e01fe763350272fafe7cb21";
    private static final Set<String> TEST_EVIDENCE = Set.of(
        "T128FluidAssetResolutionFTest",
        "CompleteFluidCatalogTest",
        "FluidTypeClientExtensionTest"
    );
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
    void claimedCatalogRangeIsUniqueExactAndPinned() throws Exception {
        List<Binding> bindings = expectedBindings();

        assertEquals(64, bindings.size());
        assertEquals(32, bindings.stream().map(Binding::target).distinct().count());
        assertEquals(FIRST_TARGET, bindings.stream().map(Binding::target).min(String::compareTo)
            .orElseThrow());
        assertEquals(LAST_TARGET, bindings.stream().map(Binding::target).max(String::compareTo)
            .orElseThrow());
        assertTrue(bindings.stream().noneMatch(
            binding -> UNJOINABLE_LEGACY_IDS.contains(binding.legacyId())));

        Map<String, Long> entriesPerTarget = bindings.stream().collect(Collectors.groupingBy(
            Binding::target,
            LinkedHashMap::new,
            Collectors.counting()
        ));
        assertTrue(entriesPerTarget.values().stream().allMatch(count -> count == 2),
            "each fluid in this range must own exactly one PNG and one mcmeta row");

        List<Binding> byKey = bindings.stream()
            .sorted(Comparator.comparing(Binding::sourceEntryKey))
            .toList();
        assertEquals(KEYSET_SHA256, sha256(byKey.stream()
            .map(Binding::sourceEntryKey)
            .collect(Collectors.joining("\n"))));
        assertEquals(BINDING_SHA256, sha256(byKey.stream()
            .map(binding -> binding.sourceEntryKey() + "\t" + binding.legacyId()
                + "\t" + binding.target())
            .collect(Collectors.joining("\n"))));
        assertEquals(SOURCE_MANIFEST_SHA256, sha256(bindings.stream()
            .sorted(Comparator.comparing(Binding::legacyId))
            .map(binding -> binding.legacyId() + "\t" + binding.sourceSha256())
            .collect(Collectors.joining("\n"))));

        for (Binding binding : bindings) {
            assertEquals(binding.sourceSha256(), sha256(ROOT.resolve("legacy-reference")
                .resolve(binding.sourcePath())));
        }
    }

    @Test
    void resolution052ContainsOnlyModernReplacementsForThePinnedBindings() throws Exception {
        Map<String, Binding> expected = expectedBindings().stream().collect(Collectors.toMap(
            Binding::sourceEntryKey,
            binding -> binding
        ));
        JsonObject batch = load("migration/resolutions/052-t128-fluid-assets-f.json");
        assertEquals(1, batch.get("schemaVersion").getAsInt());
        assertEquals(BATCH_ID, batch.get("batchId").getAsString());
        assertEquals("3703e40308c8c030763fd6297dea8b210d2a77b1",
            batch.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals(64, batch.get("scopeEntryCount").getAsInt());
        assertEquals(64, batch.get("terminalEntryCount").getAsInt());

        JsonArray entries = batch.getAsJsonArray("entries");
        assertEquals(64, entries.size());
        List<String> actualOrder = new ArrayList<>();
        for (JsonElement element : entries) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            actualOrder.add(key);
            Binding binding = expected.remove(key);
            assertNotNull(binding, "out-of-scope or duplicate resolution " + key);
            assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString());
            assertFalse("MIGRATED".equals(row.get("resolution").getAsString()));
            assertEquals(binding.target(), row.get("target").getAsString());
            assertEquals(DECISION, row.get("decision").getAsString());
            String evidence = row.get("evidence").getAsString();
            assertTrue(evidence.contains(binding.legacyId()));
            assertTrue(evidence.contains(binding.target()));
            assertTrue(evidence.contains("shared block-atlas still/flowing sprites"));
            assertTrue(evidence.contains("does not claim byte-identical legacy texture"));
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        }
        assertTrue(expected.isEmpty(), "resolution omitted pinned bindings " + expected.keySet());
        assertEquals(actualOrder.stream().sorted().toList(), actualOrder,
            "resolution entries must stay sourceEntryKey-sorted");

        Path external = ROOT.resolve(
            "migration/resolutions/012-t128-modern-replacement.json");
        if (Files.isRegularFile(external)) {
            Set<String> externalAssetKeys = stringsFromObjects(
                load(external).getAsJsonArray("entries"),
                "sourceEntryKey"
            ).stream().filter(key -> key.startsWith("assets/")).collect(Collectors.toSet());
            assertTrue(java.util.Collections.disjoint(externalAssetKeys, actualOrder),
                "resolution 052 must not duplicate the earlier external asset resolution");
        }
    }

    @Test
    void modernRuntimeKeepsPinnedSpritesAfterSourcePresentationUpgrade() throws Exception {
        Path textureRoot = ROOT.resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/fluid");
        assertEquals(STILL_SHA256, sha256(textureRoot.resolve("still.png")));
        assertEquals(FLOWING_SHA256, sha256(textureRoot.resolve("flowing.png")));

        String runtime = Files.readString(ROOT.resolve(
            "neoforge/src/main/java/org/gt6modern/neoforge/fluid/Gt6Fluids.java"
        ), StandardCharsets.UTF_8);
        assertTrue(runtime.contains("FluidPresentationCatalog.loadDefault()"));
        assertTrue(runtime.contains("PRESENTATION.require(entry.id())"));
        assertTrue(runtime.contains("appearance.texture()"));
        assertTrue(runtime.contains("appearance.tint()"));
        assertTrue(runtime.contains("public int getTintColor()"));

        assertTrue(Files.isRegularFile(ROOT.resolve(
            "core/src/test/java/org/gt6modern/core/fluid/CompleteFluidCatalogTest.java")));
        assertTrue(Files.isRegularFile(ROOT.resolve(
            "neoforge/src/test/java/org/gt6modern/neoforge/fluid/FluidTypeClientExtensionTest.java")));
        assertTrue(Files.isRegularFile(ROOT.resolve(
            "neoforge/src/test/java/org/gt6modern/neoforge/fluid/FluidSourceAppearanceTest.java")));
    }

    @Test
    void generatedLedgerCarriesExactlyThisBatchWithoutGlobalAggregateOracle() throws Exception {
        Map<String, Binding> expected = expectedBindings().stream().collect(Collectors.toMap(
            Binding::sourceEntryKey,
            binding -> binding
        ));
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Map<String, JsonObject> actual = new HashMap<>();
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            if (expected.containsKey(key)) {
                assertEquals(null, actual.put(key, row), "duplicate generated ledger row");
            }
        }
        assertEquals(64, actual.size());
        for (Map.Entry<String, Binding> entry : expected.entrySet()) {
            JsonObject row = actual.get(entry.getKey());
            assertNotNull(row, "missing generated ledger row " + entry.getKey());
            assertEquals("assets", row.get("category").getAsString());
            assertEquals(entry.getValue().legacyId(), row.get("legacyId").getAsString());
            assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString());
            assertEquals(entry.getValue().target(), row.get("target").getAsString());
            assertEquals(DECISION, row.get("decision").getAsString());
            assertEquals(BATCH_ID, row.get("reviewSource").getAsString());
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
        }
    }

    private static List<Binding> expectedBindings() throws Exception {
        JsonArray assets = load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("assets");
        JsonArray fluids = load("migration/generated/fluid-catalog.json")
            .getAsJsonArray("fluids");

        Map<String, Set<String>> targetsByLegacyName = new HashMap<>();
        for (JsonElement element : fluids) {
            JsonObject fluid = element.getAsJsonObject();
            String target = fluid.get("id").getAsString();
            for (JsonElement name : fluid.getAsJsonArray("legacyNames")) {
                targetsByLegacyName.computeIfAbsent(
                    name.getAsString(), ignored -> new HashSet<>()
                ).add(target);
            }
        }

        List<Binding> result = new ArrayList<>();
        for (JsonElement element : assets) {
            JsonObject asset = element.getAsJsonObject();
            String legacyId = asset.get("legacyId").getAsString();
            if (!legacyId.startsWith("textures/blocks/fluids/")) {
                continue;
            }
            String legacyName = fluidAssetName(legacyId);
            Set<String> matches = targetsByLegacyName.getOrDefault(legacyName, Set.of());
            List<String> rangeMatches = matches.stream()
                .filter(T128FluidAssetResolutionFTest::inTargetRange)
                .sorted()
                .toList();
            if (rangeMatches.isEmpty()) {
                continue;
            }
            assertEquals(1, matches.size(),
                "fluid asset must join exactly one complete-catalog identity: " + legacyId);
            assertEquals(1, rangeMatches.size(),
                "fluid asset must join exactly one identity in the claimed range: " + legacyId);

            JsonObject source = asset.getAsJsonObject("source");
            assertEquals("assets", asset.get("category").getAsString());
            assertEquals("asset-file", asset.get("kind").getAsString());
            assertEquals("UNREVIEWED", asset.get("reviewState").getAsString());
            result.add(new Binding(
                asset.get("entryKey").getAsString(),
                legacyId,
                rangeMatches.getFirst(),
                source.get("path").getAsString(),
                source.get("fileSha256").getAsString().toLowerCase(java.util.Locale.ROOT)
            ));
        }
        return List.copyOf(result);
    }

    private static boolean inTargetRange(String target) {
        return target.compareTo(FIRST_TARGET) >= 0 && target.compareTo(LAST_TARGET) <= 0;
    }

    private static String fluidAssetName(String legacyId) {
        String prefix = "textures/blocks/fluids/";
        String name = legacyId.substring(prefix.length());
        if (name.endsWith(".png.mcmeta")) {
            return name.substring(0, name.length() - ".png.mcmeta".length());
        }
        if (name.endsWith(".png")) {
            return name.substring(0, name.length() - ".png".length());
        }
        throw new AssertionError("unexpected fluid asset extension: " + legacyId);
    }

    private static JsonObject load(String relativePath) throws IOException {
        return load(ROOT.resolve(relativePath));
    }

    private static JsonObject load(Path path) throws IOException {
        return JsonParser.parseString(
            Files.readString(path, StandardCharsets.UTF_8)
        ).getAsJsonObject();
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> result = new HashSet<>();
        array.forEach(element -> result.add(element.getAsString()));
        return result;
    }

    private static Set<String> stringsFromObjects(JsonArray array, String field) {
        Set<String> result = new HashSet<>();
        array.forEach(element -> result.add(
            element.getAsJsonObject().get(field).getAsString()
        ));
        return result;
    }

    private static String sha256(Path path) throws IOException {
        return sha256(Files.readAllBytes(path));
    }

    private static String sha256(String value) {
        return sha256(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(byte[] value) {
        try {
            return java.util.HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(value)
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError("SHA-256 is required by the JRE", exception);
        }
    }

    private record Binding(
        String sourceEntryKey,
        String legacyId,
        String target,
        String sourcePath,
        String sourceSha256
    ) {
    }
}
