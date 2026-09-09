// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Locks only the sixteen evidence-backed D109 Glowtus asset resolutions. */
class GlowtusAssetResolutionLedgerTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String BATCH_ID = "046-t128-assets-glowtus";
    private static final String KEYSET_SHA256 =
        "58e215b0c24a05c323e6f8d875c6ca9d5946146af4095ac40ac7536c6d1b1095";
    private static final List<Asset> ASSETS = List.of(
        asset("black", 0, "f31d580a57470d24",
            "862ccd951d8521a36a449035457343cd57a616bb0361be5bdca7fc2b346c18ba"),
        asset("red", 1, "9c28df708aa99bd1",
            "905791fa84f360b0c34e5baddfcc43455a6206cf20864d84b154a05cb3fc6b4d"),
        asset("green", 2, "c7b49d06cdc7d101",
            "52986651284823b3f253cbd6a7165c3ed8fb2ecee8567cb4b38e043ee32e48f7"),
        asset("brown", 3, "2134e900dadaf357",
            "f36b9d1dd7740bc1b84e78be3d4388ddaa4b33a8449014a1b9b618f3e5e2fd3f"),
        asset("blue", 4, "0a12fed7128328b4",
            "a2490641e78642e21e6934395ca6d2e07d7bf4be736a05d1c5d787d19bf931c9"),
        asset("purple", 5, "162050cc0f07d7ed",
            "5f9e2f8df7dcc8b3713c4df31682b8340b9928707c5813c5ceda5ad97c74ac37"),
        asset("cyan", 6, "2a409d4e7faedcdf",
            "09dd946b27258f0718a6db15f30c7c387c4dcf3fc3105087ca5a310caba9b894"),
        asset("light_gray", 7, "96cefcc2b3a77a9c",
            "f543df2d480bec55486f70f6aa09f5659787272c6f6e65a713643ed557f5c470"),
        asset("gray", 8, "eeb2fef3000a81e4",
            "93cd63048436a25c3a096cce38d7df54485a93e8af6a3aecbceff3e9a44c08f4"),
        asset("pink", 9, "edf78c8790ddd7f0",
            "27699752c7a59bbc5702564129f58a471896116e9d6493176a73fa46d84b4745"),
        asset("lime", 10, "7ce35e5ddaccbc03",
            "70ded381419441ee4dee76b2381f501528b3a82e87b34c7adc914ea54692ddd6"),
        asset("yellow", 11, "98b90471864da347",
            "724da7d31c0c1795a8cb815950a69c4f9bb0c97176ff9b824a43866547bd557a"),
        asset("light_blue", 12, "74d23c7b47e83f06",
            "a719b4209aab347aad33eb1c4a1837c96dd3e0417927085a3a4b818c1d925eff"),
        asset("magenta", 13, "bad9a64224a8480a",
            "195e2827790fcddff190b4bd0ba28290773b5272f5413614cd83ac86396070b7"),
        asset("orange", 14, "e28351508e67199b",
            "b4ce4f7761ca4f22270d8a1131f5706be7096d6cd273f0e3f1795e47137fc284"),
        asset("white", 15, "f65942197da99f15",
            "4fd8e422eba637edacfee6259056dda4cf653262df70644e87eaa4ca2b5e9540")
    );
    private static final Map<String, Asset> BY_KEY = ASSETS.stream().collect(
        Collectors.toUnmodifiableMap(Asset::sourceEntryKey, asset -> asset)
    );

    @Test
    void inventoryLocksExactlyTheSixteenUnreviewedGlowtusAssets() throws Exception {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        assertEquals(LEGACY_COMMIT, inventory.get("legacyCommit").getAsString());

        Map<String, Asset> found = new HashMap<>();
        for (JsonElement element : inventory.getAsJsonObject("categories").getAsJsonArray("assets")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("entryKey").getAsString();
            Asset expected = BY_KEY.get(key);
            if (expected == null) {
                continue;
            }
            assertEquals(expected.legacyId(), entry.get("legacyId").getAsString(), key);
            assertEquals("asset-file", entry.get("kind").getAsString(), key);
            assertEquals("UNREVIEWED", entry.get("reviewState").getAsString(), key);
            JsonObject source = entry.getAsJsonObject("source");
            assertEquals("src/main/resources/assets/gregtech/" + expected.legacyId(),
                source.get("path").getAsString(), key);
            assertEquals(1, source.get("line").getAsInt(), key);
            assertFalse(found.containsKey(key), "duplicate inventory key " + key);
            found.put(key, expected);
        }

        assertEquals(BY_KEY.keySet(), found.keySet());
    }

    @Test
    void resolution046ContainsOnlyTheProvenD109Targets() throws Exception {
        JsonObject resolution = load("migration/resolutions/046-t128-assets-glowtus.json");
        assertEquals(BATCH_ID, resolution.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, resolution.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", resolution.get("reviewStatus").getAsString());
        assertEquals(16, resolution.get("runtimeReadyCount").getAsInt());

        Set<String> found = new HashSet<>();
        for (JsonElement element : resolution.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            Asset expected = BY_KEY.get(key);
            assertNotNull(expected, key);
            assertTrue(found.add(key), "duplicate resolution key " + key);
            assertEquals("MIGRATED", entry.get("resolution").getAsString(), key);
            assertEquals(expected.target(), entry.get("target").getAsString(), key);
            assertEquals("D109", entry.get("decision").getAsString(), key);
            String evidence = entry.get("evidence").getAsString();
            assertTrue(evidence.contains(expected.sha256()), key);
            assertTrue(evidence.contains("state " + expected.variant()), key);
            Set<String> tests = strings(entry.getAsJsonArray("testEvidence"));
            assertTrue(tests.contains("GlowtusResourcesTest"), key);
            assertTrue(tests.contains("GlowtusAssetResolutionLedgerTest"), key);
        }
        assertEquals(BY_KEY.keySet(), found);
    }

    @Test
    void bothSidesAndGeneratedStateBindingsMatchTheD109Contract() throws Exception {
        Path root = repoRoot();
        Path legacy = root.resolve(
            "legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets"
        );
        Path modern = root.resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/glowtus"
        );
        assertEquals(
            ASSETS.stream().map(Asset::legacyFileName).collect(Collectors.toCollection(TreeSet::new)),
            fileNames(legacy, "GLOWTUS_", ".png")
        );
        assertEquals(
            ASSETS.stream().map(asset -> asset.color() + ".png")
                .collect(Collectors.toCollection(TreeSet::new)),
            fileNames(modern, "", ".png")
        );

        Path generated = root.resolve("neoforge/src/generated/resources/assets/gt6modern");
        JsonObject variants = load(generated.resolve("blockstates/glowtus.json"))
            .getAsJsonObject("variants");
        assertEquals(
            ASSETS.stream().map(asset -> "variant=" + asset.variant())
                .collect(Collectors.toCollection(TreeSet::new)),
            variants.keySet()
        );
        assertEquals(
            ASSETS.stream().map(asset -> "glowtus_" + asset.color() + ".json")
                .collect(Collectors.toCollection(TreeSet::new)),
            fileNames(generated.resolve("models/block"), "glowtus_", ".json")
        );

        for (Asset asset : ASSETS) {
            byte[] source = Files.readAllBytes(legacy.resolve(asset.legacyFileName()));
            byte[] destination = Files.readAllBytes(modern.resolve(asset.color() + ".png"));
            assertEquals(asset.sha256(), sha256(source), asset.color());
            assertEquals(asset.sha256(), sha256(destination), asset.color());
            assertArrayEquals(source, destination, asset.color());

            assertEquals("gt6modern:block/glowtus_" + asset.color(),
                variants.getAsJsonObject("variant=" + asset.variant())
                    .get("model").getAsString(), asset.color());
            JsonObject model = load(generated.resolve(
                "models/block/glowtus_" + asset.color() + ".json"
            ));
            assertEquals("minecraft:block/block", model.get("parent").getAsString(), asset.color());
            assertEquals(asset.textureReference(),
                model.getAsJsonObject("textures").get("all").getAsString(), asset.color());
            assertEquals("#all", model.getAsJsonObject("textures").get("particle").getAsString());
            var elements = model.getAsJsonArray("elements");
            assertEquals(1, elements.size());
            var element = elements.get(0).getAsJsonObject();
            assertEquals(JsonParser.parseString("[0,0,0]"), element.getAsJsonArray("from"));
            assertEquals(JsonParser.parseString("[16,0.25,16]"), element.getAsJsonArray("to"));
            assertEquals(Set.of("down", "up"), element.getAsJsonObject("faces").keySet());
        }
        assertEquals("gt6modern:block/glowtus_black",
            load(generated.resolve("models/item/glowtus.json")).get("parent").getAsString());
    }

    @Test
    void generatedLedgerChangesExactlyTheSixteenOwnedKeys() throws Exception {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Map<String, JsonObject> found = new HashMap<>();
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            Asset expected = BY_KEY.get(key);
            if (expected == null) {
                continue;
            }
            assertFalse(found.containsKey(key), "duplicate ledger key " + key);
            assertEquals("assets", entry.get("category").getAsString(), key);
            assertEquals(expected.legacyId(), entry.get("legacyId").getAsString(), key);
            assertEquals(1, entry.get("sourceLine").getAsInt(), key);
            assertEquals("MIGRATED", entry.get("resolution").getAsString(), key);
            assertEquals(expected.target(), entry.get("target").getAsString(), key);
            assertEquals("D109", entry.get("decision").getAsString(), key);
            assertEquals(BATCH_ID, entry.get("reviewSource").getAsString(), key);
            Set<String> tests = strings(entry.getAsJsonArray("testEvidence"));
            assertTrue(tests.contains("GlowtusResourcesTest"), key);
            assertTrue(tests.contains("GlowtusAssetResolutionLedgerTest"), key);
            found.put(key, entry);
        }
        assertEquals(BY_KEY.keySet(), found.keySet());
        String sortedLedgerKeys = found.keySet().stream().sorted()
            .collect(Collectors.joining("\n"));
        assertEquals(KEYSET_SHA256, sha256(sortedLedgerKeys.getBytes(StandardCharsets.UTF_8)));
    }

    private static Asset asset(String color, int variant, String suffix, String sha256) {
        String upper = color.toUpperCase(java.util.Locale.ROOT);
        return new Asset(
            "assets/textures-blocks-iconsets-glowtus_" + color + ".png-" + suffix,
            "textures/blocks/iconsets/GLOWTUS_" + upper + ".png",
            color,
            variant,
            sha256
        );
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> values = new HashSet<>();
        for (JsonElement element : array) {
            values.add(element.getAsString());
        }
        return Set.copyOf(values);
    }

    private static Set<String> fileNames(Path directory, String prefix, String suffix)
            throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(Files::isRegularFile)
                .map(path -> path.getFileName().toString())
                .filter(name -> name.startsWith(prefix) && name.endsWith(suffix))
                .collect(Collectors.toCollection(TreeSet::new));
        }
    }

    private static JsonObject load(String relativePath) throws IOException {
        return load(repoRoot().resolve(relativePath));
    }

    private static JsonObject load(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
            .getAsJsonObject();
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot")).toAbsolutePath();
    }

    private record Asset(
        String sourceEntryKey,
        String legacyId,
        String color,
        int variant,
        String sha256
    ) {
        String legacyFileName() {
            return "GLOWTUS_" + color.toUpperCase(java.util.Locale.ROOT) + ".png";
        }

        String target() {
            return "assets/gt6modern/textures/block/glowtus/" + color + ".png";
        }

        String textureReference() {
            return "gt6modern:block/glowtus/" + color;
        }
    }
}
