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
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** Locks only resolution 050's replacement of legacy per-fluid sprite assets. */
class FluidAssetResolutionDLedgerTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"))
        .toAbsolutePath();
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String BATCH_ID = "050-t128-assets-fluid-render-d";
    private static final String FIRST_TARGET = "gt6modern:hothelium";
    private static final String LAST_TARGET = "gt6modern:maplesap";
    private static final String KEYSET_SHA256 =
        "ec438c5cb37d4ae7014291b335b5da43c017db699acec19431c55695dc80b213";
    private static final String BINDING_SHA256 =
        "d502835bd168b0e1cee4dabcd0049bfb6e310d7d6024e11426e1c77e56482a52";
    private static final String SOURCE_MANIFEST_SHA256 =
        "60ba245cd0b48541d578dfc1a191e451d30d767118052257d582df113e61d774";
    private static final String SHARED_STILL_SHA256 =
        "91c13c255ba9394764dcb527dee4afc606313bcc2ce6303b009a6f630d73d681";
    private static final String SHARED_FLOWING_SHA256 =
        "b73d726d0f89cac7465489d7f0adccfca883857f2e01fe763350272fafe7cb21";
    private static final Set<String> TEST_EVIDENCE = Set.of(
        "FluidAssetResolutionDLedgerTest",
        "CompleteFluidCatalogTest",
        "FluidTypeClientExtensionTest"
    );
    private static final Set<String> EXTERNAL_012_KEYS_IN_RANGE = Set.of(
        "assets/textures-blocks-fluids-ice.png-449b8ddf8907d440",
        "assets/textures-blocks-fluids-indigo.png-58fcefcba50b19f5",
        "assets/textures-blocks-fluids-kerosine.png-e29f3e113d59bd2f",
        "assets/textures-blocks-fluids-latex.png-296714a426a656e4",
        "assets/textures-blocks-fluids-lubricant.png-f7e8f22433ba6fcf"
    );

    @Test
    void inventoryAndCatalogJoinToTheExactOwnedScope() throws Exception {
        Map<String, Binding> owned = selectOwnedBindings();

        assertEquals(64, owned.size());
        assertEquals(30, owned.values().stream()
            .filter(binding -> binding.legacyId().endsWith(".png"))
            .count());
        assertEquals(34, owned.values().stream()
            .filter(binding -> binding.legacyId().endsWith(".png.mcmeta"))
            .count());
        assertEquals(35, owned.values().stream()
            .map(Binding::target)
            .collect(java.util.stream.Collectors.toSet())
            .size());

        assertEquals(KEYSET_SHA256, sha256(String.join("\n", owned.keySet())));
        assertEquals(BINDING_SHA256, sha256(String.join("\n", owned.values().stream()
            .map(binding -> binding.sourceEntryKey() + "\t" + binding.legacyId()
                + "\t" + binding.target())
            .toList())));
        assertEquals(SOURCE_MANIFEST_SHA256, sha256(String.join("\n", owned.values().stream()
            .sorted(Comparator.comparing(Binding::legacyId))
            .map(binding -> binding.legacyId() + "\t" + binding.sourceSha256())
            .toList())));

        for (Binding binding : owned.values()) {
            Path rawSource = ROOT.resolve(
                "legacy-reference/src/main/resources/assets/gregtech"
            ).resolve(binding.legacyId());
            assertTrue(Files.isRegularFile(rawSource), binding.legacyId());
            // D165 blob contract: expected fingerprints pin the blob content.
            assertEquals(binding.sourceSha256(), BlobDigestTestSupport.legacyBlobSha256(ROOT,
                "src/main/resources/assets/gregtech/" + binding.legacyId()),
                binding.legacyId());
        }
    }

    @Test
    void resolution050ContainsOnlyModernReplacementsWithRuntimeEvidence() throws Exception {
        Map<String, Binding> owned = selectOwnedBindings();
        JsonObject batch = load("migration/resolutions/050-t128-assets-fluid-render-d.json");
        assertEquals(BATCH_ID, batch.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, batch.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals(64, batch.get("scopeEntryCount").getAsInt());
        assertEquals(64, batch.get("terminalEntryCount").getAsInt());
        assertEquals(35, batch.get("modernTargetCount").getAsInt());
        assertEquals(30, batch.get("sourcePngCount").getAsInt());
        assertEquals(34, batch.get("sourceMcmetaCount").getAsInt());

        List<String> actualOrder = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (JsonElement element : batch.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            actualOrder.add(key);
            assertTrue(seen.add(key), "duplicate resolution key " + key);
            Binding binding = owned.get(key);
            assertNotNull(binding, "out-of-scope resolution " + key);
            assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString(), key);
            assertEquals(binding.target(), row.get("target").getAsString(), key);
            assertEquals("D072", row.get("decision").getAsString(), key);
            String evidence = row.get("evidence").getAsString();
            assertTrue(evidence.contains(binding.legacyId()), key);
            assertTrue(evidence.contains(binding.sourceSha256()), key);
            assertTrue(evidence.contains("shared block/fluid/{still,flowing} sprites"), key);
            assertTrue(evidence.contains("byte-for-byte visual equivalence is not claimed"), key);
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")), key);
        }
        assertEquals(new ArrayList<>(new TreeMap<>(owned).keySet()), actualOrder);
    }

    @Test
    void generatedLedgerChangesExactlyTheOwnedKeys() throws Exception {
        Map<String, Binding> owned = selectOwnedBindings();
        Map<String, JsonObject> ledgerRows = new TreeMap<>();
        for (JsonElement element : load("migration/generated/semantic-coverage-ledger.json")
                .getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            if (owned.containsKey(key)) {
                assertEquals(null, ledgerRows.put(key, row), "duplicate ledger key " + key);
            }
        }
        assertEquals(owned.keySet(), ledgerRows.keySet());
        for (Map.Entry<String, Binding> entry : owned.entrySet()) {
            String key = entry.getKey();
            Binding binding = entry.getValue();
            JsonObject row = ledgerRows.get(key);
            assertEquals("assets", row.get("category").getAsString(), key);
            assertEquals(binding.legacyId(), row.get("legacyId").getAsString(), key);
            assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString(), key);
            assertEquals(binding.target(), row.get("target").getAsString(), key);
            assertEquals("D072", row.get("decision").getAsString(), key);
            assertEquals(BATCH_ID, row.get("reviewSource").getAsString(), key);
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")), key);
        }
    }

    @Test
    void sharedIssue38SpritesStayPinned() throws Exception {
        Path sprites = ROOT.resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/fluid"
        );
        assertEquals(SHARED_STILL_SHA256,
            sha256(Files.readAllBytes(sprites.resolve("still.png"))));
        assertEquals(SHARED_FLOWING_SHA256,
            sha256(Files.readAllBytes(sprites.resolve("flowing.png"))));

        String runtime = Files.readString(ROOT.resolve(
            "neoforge/src/main/java/org/gt6modern/neoforge/fluid/Gt6Fluids.java"
        ), StandardCharsets.UTF_8);
        assertTrue(runtime.contains("\"block/fluid/still\""));
        assertTrue(runtime.contains("\"block/fluid/flowing\""));
        assertTrue(runtime.contains("entry.definition().color()"));
        assertTrue(runtime.contains("public int getTintColor()"));
    }

    private static Map<String, Binding> selectOwnedBindings() throws IOException {
        JsonObject catalog = load("migration/generated/fluid-catalog.json");
        Map<String, String> targetByLegacyName = new HashMap<>();
        Set<String> targetIdsInRange = new TreeSet<>();
        for (JsonElement element : catalog.getAsJsonArray("fluids")) {
            JsonObject fluid = element.getAsJsonObject();
            String target = fluid.get("id").getAsString();
            if (target.compareTo(FIRST_TARGET) < 0 || target.compareTo(LAST_TARGET) > 0) {
                continue;
            }
            assertTrue(targetIdsInRange.add(target), "duplicate catalog target " + target);
            for (JsonElement legacyName : fluid.getAsJsonArray("legacyNames")) {
                String name = legacyName.getAsString();
                String previous = targetByLegacyName.putIfAbsent(name, target);
                assertTrue(previous == null || previous.equals(target),
                    "ambiguous legacy fluid name " + name);
            }
        }
        assertEquals(41, targetIdsInRange.size(), "catalog identities in the owned id range");

        Map<String, Binding> joined = new TreeMap<>();
        Map<String, Binding> excluded = new TreeMap<>();
        JsonArray assets = load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("assets");
        for (JsonElement element : assets) {
            JsonObject row = element.getAsJsonObject();
            String legacyId = row.get("legacyId").getAsString();
            if (!legacyId.startsWith("textures/blocks/fluids/")) {
                continue;
            }
            String target = targetByLegacyName.get(assetBaseName(legacyId));
            if (target == null) {
                continue;
            }
            String key = row.get("entryKey").getAsString();
            JsonObject source = row.getAsJsonObject("source");
            assertEquals("UNREVIEWED", row.get("reviewState").getAsString(), key);
            assertEquals(1, source.get("line").getAsInt(), key);
            assertEquals("src/main/resources/assets/gregtech/" + legacyId,
                source.get("path").getAsString(), key);
            Binding binding = new Binding(
                key,
                legacyId,
                source.get("fileSha256").getAsString(),
                target
            );
            if (EXTERNAL_012_KEYS_IN_RANGE.contains(key)) {
                assertEquals(null, excluded.put(key, binding), "duplicate external key " + key);
            } else {
                assertEquals(null, joined.put(key, binding), "duplicate joined key " + key);
            }
        }
        assertEquals(EXTERNAL_012_KEYS_IN_RANGE, excluded.keySet());
        assertEquals(64, joined.size());
        assertFalse(joined.keySet().stream().anyMatch(EXTERNAL_012_KEYS_IN_RANGE::contains));
        return joined;
    }

    private static String assetBaseName(String legacyId) {
        String leaf = legacyId.substring(legacyId.lastIndexOf('/') + 1);
        if (leaf.endsWith(".png.mcmeta")) {
            return leaf.substring(0, leaf.length() - ".png.mcmeta".length());
        }
        if (leaf.endsWith(".png")) {
            return leaf.substring(0, leaf.length() - ".png".length());
        }
        return "";
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> result = new TreeSet<>();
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

    private static String sha256(String value) {
        return sha256(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError("SHA-256 is required by the JRE", exception);
        }
    }

    private record Binding(
        String sourceEntryKey,
        String legacyId,
        String sourceSha256,
        String target
    ) {
    }
}
