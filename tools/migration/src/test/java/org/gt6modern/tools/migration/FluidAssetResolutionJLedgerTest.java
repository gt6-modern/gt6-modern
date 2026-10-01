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
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Locks only resolution 056: the reedwater-through-wine legacy fluid-art slice.
 *
 * <p>The old per-fluid PNG/animation files are not copied. Each uniquely joins
 * to a complete-catalog fluid whose client type uses the two shared sprites and
 * that catalog entry's tint. This is a platform replacement, not visual parity.
 */
class FluidAssetResolutionJLedgerTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String BATCH_ID = "056-t128-fluid-assets-j";
    private static final String MIN_TARGET = "gt6modern:reedwater";
    private static final String MAX_TARGET = "gt6modern:wine";
    private static final String FLUID_ASSET_PREFIX = "textures/blocks/fluids/";
    private static final String KEYSET_SHA256 =
        "e55f4d3454dcab3504fb43a893d7753e4bac3848109a354466fcfaf44176b56a";
    private static final String BINDING_SHA256 =
        "8e0f84f73fb10cb5434746c402c5821e50f800f2fd4bf064071a4f95c5a4f4c9";
    private static final String SOURCE_MANIFEST_SHA256 =
        "b9a7d8bccccf3347d5b33ef5777749d706a9edc56457a9ad09e22f4a434a851e";
    private static final String EXTERNAL_012_KEYSET_SHA256 =
        "8410b51a519e973b27dcf532d24858c519486a3bc14f61a34bb74fa3102dba50";
    private static final String STILL_SHA256 =
        "91c13c255ba9394764dcb527dee4afc606313bcc2ce6303b009a6f630d73d681";
    private static final String FLOWING_SHA256 =
        "b73d726d0f89cac7465489d7f0adccfca883857f2e01fe763350272fafe7cb21";

    /** Asset keys already owned by external resolution 012; never claim them again. */
    private static final Set<String> EXTERNAL_RESOLUTION_012_KEYS = Set.of(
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

    /** Asset files that do not have a unique complete-catalog join. */
    private static final Set<String> UNJOINABLE_LEGACY_IDS = Set.of(
        FLUID_ASSET_PREFIX + "cfoam.png",
        FLUID_ASSET_PREFIX + "cfoam.png.mcmeta",
        FLUID_ASSET_PREFIX + "dyes.chemical.png",
        FLUID_ASSET_PREFIX + "dyes.chemical.png.mcmeta",
        FLUID_ASSET_PREFIX + "dyes.flower.png",
        FLUID_ASSET_PREFIX + "dyes.flower.png.mcmeta",
        FLUID_ASSET_PREFIX + "dyes.water.png",
        FLUID_ASSET_PREFIX + "dyes.water.png.mcmeta",
        FLUID_ASSET_PREFIX + "lithium.png.mcmeta",
        FLUID_ASSET_PREFIX + "potion.png",
        FLUID_ASSET_PREFIX + "potion.png.mcmeta",
        FLUID_ASSET_PREFIX + "potion.saltywater.png",
        FLUID_ASSET_PREFIX + "potion.saltywater.png.mcmeta"
    );

    @Test
    void inventoryAndCatalogDeriveExactlyTheOwnedUniqueBindings() throws Exception {
        Map<String, Binding> bindings = deriveBindings();
        assertEquals(64, bindings.size(), "resolution 056 owned keys");
        assertEquals(33, bindings.values().stream().map(Binding::target)
            .collect(Collectors.toSet()).size(), "resolution 056 target fluids");
        assertEquals(31, bindings.values().stream()
            .filter(binding -> binding.legacyId().endsWith(".png")).count());
        assertEquals(33, bindings.values().stream()
            .filter(binding -> binding.legacyId().endsWith(".png.mcmeta")).count());
        assertTrue(bindings.values().stream().anyMatch(binding -> binding.target().equals(MIN_TARGET)));
        assertTrue(bindings.values().stream().anyMatch(binding -> binding.target().equals(MAX_TARGET)));

        String keys = String.join("\n", bindings.keySet());
        assertEquals(KEYSET_SHA256, sha256(keys.getBytes(StandardCharsets.UTF_8)));
        String bindingManifest = bindings.values().stream()
            .map(binding -> binding.sourceEntryKey() + "\t" + binding.legacyId()
                + "\t" + binding.target())
            .collect(Collectors.joining("\n"));
        assertEquals(BINDING_SHA256,
            sha256(bindingManifest.getBytes(StandardCharsets.UTF_8)));

        List<Binding> byLegacyId = new ArrayList<>(bindings.values());
        byLegacyId.sort(Comparator.comparing(Binding::legacyId));
        List<String> sourceManifest = new ArrayList<>();
        for (Binding binding : byLegacyId) {
            Path source = repoRoot().resolve(
                "legacy-reference/src/main/resources/assets/gregtech/" + binding.legacyId());
            assertTrue(Files.isRegularFile(source), binding.legacyId());
            // D165 blob contract: expected fingerprints pin the blob content.
            sourceManifest.add(binding.legacyId() + "\t"
                + BlobDigestTestSupport.legacyBlobSha256(repoRoot(),
                    "src/main/resources/assets/gregtech/" + binding.legacyId()));
        }
        assertEquals(SOURCE_MANIFEST_SHA256,
            sha256(String.join("\n", sourceManifest).getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void external012AndUnjoinableAssetsStayOutsideThisResolution() throws Exception {
        assertEquals(33, EXTERNAL_RESOLUTION_012_KEYS.size());
        assertEquals(EXTERNAL_012_KEYSET_SHA256, sha256(String.join("\n",
            new TreeSet<>(EXTERNAL_RESOLUTION_012_KEYS)).getBytes(StandardCharsets.UTF_8)));
        assertEquals(13, UNJOINABLE_LEGACY_IDS.size());

        Set<String> resolutionKeys = resolutionEntries().keySet();
        assertTrue(EXTERNAL_RESOLUTION_012_KEYS.stream().noneMatch(resolutionKeys::contains));
        Map<String, Binding> derived = deriveBindings();
        assertTrue(derived.values().stream()
            .noneMatch(binding -> UNJOINABLE_LEGACY_IDS.contains(binding.legacyId())));
        assertFalse(resolutionKeys.contains(
            "assets/textures-blocks-fluids-steam.png-4292ce1b261d05db"));
        assertFalse(resolutionKeys.contains(
            "assets/textures-blocks-fluids-tea.png-4c1e1e380b1f26e7"));
    }

    @Test
    void resolution056ContainsOnlyModernReplacementEntriesForTheDerivedTargets()
            throws Exception {
        JsonObject resolution = load("migration/resolutions/056-t128-fluid-assets-j.json");
        assertEquals(BATCH_ID, resolution.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, resolution.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", resolution.get("reviewStatus").getAsString());
        assertEquals("T128-ASSET-FLUID-RENDER-J", resolution.get("taskId").getAsString());
        assertEquals(64, resolution.get("runtimeReadyCount").getAsInt());

        Map<String, Binding> expected = deriveBindings();
        Map<String, JsonObject> actual = resolutionEntries();
        assertEquals(expected.keySet(), actual.keySet());
        for (Map.Entry<String, Binding> expectedEntry : expected.entrySet()) {
            String key = expectedEntry.getKey();
            Binding binding = expectedEntry.getValue();
            JsonObject entry = actual.get(key);
            assertEquals("MODERN_REPLACEMENT", entry.get("resolution").getAsString(), key);
            assertEquals(binding.target(), entry.get("target").getAsString(), key);
            assertEquals("D072", entry.get("decision").getAsString(), key);
            String evidence = entry.get("evidence").getAsString();
            assertTrue(evidence.contains(binding.legacyId()), key);
            assertTrue(evidence.contains(binding.target()), key);
            assertTrue(evidence.contains("shared still/flowing sprites"), key);
            assertTrue(evidence.contains("catalog tint"), key);
            assertEquals(Set.of(
                "CompleteFluidCatalogTest",
                "FluidTypeClientExtensionTest",
                "FluidAssetResolutionJLedgerTest"
            ), strings(entry.getAsJsonArray("testEvidence")), key);
        }
    }

    @Test
    void sharedSpritesAreTheExactRuntimeReplacementAssets() throws Exception {
        Path sprites = repoRoot().resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/fluid");
        assertEquals(STILL_SHA256, sha256(Files.readAllBytes(sprites.resolve("still.png"))));
        assertEquals(FLOWING_SHA256,
            sha256(Files.readAllBytes(sprites.resolve("flowing.png"))));
    }

    @Test
    void generatedLedgerCarriesExactlyTheOwnedBindingsAndEvidence() throws Exception {
        Map<String, Binding> expected = deriveBindings();
        Map<String, JsonObject> found = new TreeMap<>();
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            Binding binding = expected.get(key);
            if (binding == null) {
                continue;
            }
            assertFalse(found.containsKey(key), "duplicate ledger key " + key);
            assertEquals("assets", entry.get("category").getAsString(), key);
            assertEquals(binding.legacyId(), entry.get("legacyId").getAsString(), key);
            assertEquals("MODERN_REPLACEMENT", entry.get("resolution").getAsString(), key);
            assertEquals(binding.target(), entry.get("target").getAsString(), key);
            assertEquals("D072", entry.get("decision").getAsString(), key);
            assertEquals(BATCH_ID, entry.get("reviewSource").getAsString(), key);
            assertEquals(Set.of(
                "CompleteFluidCatalogTest",
                "FluidTypeClientExtensionTest",
                "FluidAssetResolutionJLedgerTest"
            ), strings(entry.getAsJsonArray("testEvidence")), key);
            found.put(key, entry);
        }
        assertEquals(expected.keySet(), found.keySet());
    }

    private static Map<String, Binding> deriveBindings() throws Exception {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        assertEquals(LEGACY_COMMIT, inventory.get("legacyCommit").getAsString());
        Map<String, JsonObject> assetsByLegacyId = new HashMap<>();
        JsonArray assets = inventory.getAsJsonObject("categories").getAsJsonArray("assets");
        for (JsonElement element : assets) {
            JsonObject asset = element.getAsJsonObject();
            String legacyId = asset.get("legacyId").getAsString();
            if (!legacyId.startsWith(FLUID_ASSET_PREFIX)) {
                continue;
            }
            JsonObject previous = assetsByLegacyId.put(legacyId, asset);
            assertTrue(previous == null, "duplicate fluid asset legacyId " + legacyId);
        }

        JsonObject catalog = load("migration/generated/fluid-catalog.json");
        assertEquals(LEGACY_COMMIT, catalog.get("legacyCommit").getAsString());
        Map<String, Binding> bindings = new TreeMap<>();
        Map<String, String> legacyIdTargets = new HashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("fluids")) {
            JsonObject fluid = element.getAsJsonObject();
            String target = fluid.get("id").getAsString();
            if (target.compareTo(MIN_TARGET) < 0 || target.compareTo(MAX_TARGET) > 0) {
                continue;
            }
            for (JsonElement legacyNameElement : fluid.getAsJsonArray("legacyNames")) {
                String legacyName = legacyNameElement.getAsString();
                for (String suffix : List.of(".png", ".png.mcmeta")) {
                    String legacyId = FLUID_ASSET_PREFIX + legacyName + suffix;
                    if (UNJOINABLE_LEGACY_IDS.contains(legacyId)) {
                        continue;
                    }
                    JsonObject asset = assetsByLegacyId.get(legacyId);
                    if (asset == null) {
                        continue;
                    }
                    String key = asset.get("entryKey").getAsString();
                    if (EXTERNAL_RESOLUTION_012_KEYS.contains(key)) {
                        continue;
                    }
                    assertEquals("UNREVIEWED", asset.get("reviewState").getAsString(), key);
                    JsonObject source = asset.getAsJsonObject("source");
                    assertEquals("src/main/resources/assets/gregtech/" + legacyId,
                        source.get("path").getAsString(), key);
                    assertEquals(1, source.get("line").getAsInt(), key);

                    String previousTarget = legacyIdTargets.putIfAbsent(legacyId, target);
                    assertTrue(previousTarget == null || previousTarget.equals(target),
                        "non-unique catalog join for " + legacyId);
                    Binding binding = new Binding(key, legacyId, target);
                    Binding previous = bindings.putIfAbsent(key, binding);
                    assertTrue(previous == null || previous.equals(binding),
                        "non-unique source-key join for " + key);
                }
            }
        }
        return bindings;
    }

    private static Map<String, JsonObject> resolutionEntries() throws IOException {
        Map<String, JsonObject> entries = new TreeMap<>();
        JsonObject resolution = load("migration/resolutions/056-t128-fluid-assets-j.json");
        for (JsonElement element : resolution.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            assertTrue(entries.put(key, entry) == null, "duplicate resolution key " + key);
        }
        return entries;
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> values = new HashSet<>();
        for (JsonElement element : array) {
            values.add(element.getAsString());
        }
        return Set.copyOf(values);
    }

    private static JsonObject load(String relativePath) throws IOException {
        Path path = repoRoot().resolve(relativePath);
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
            .getAsJsonObject();
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot")).toAbsolutePath();
    }

    private record Binding(String sourceEntryKey, String legacyId, String target) {}
}
