// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Locks resolution 045 to the four exact D105 colored-clay asset migrations. */
class ColoredClayAssetResolutionLedgerTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String KEYSET_SHA256 =
        "26656054b8461e55b06f53ccf5f93fa17fa2baf5cf874651a5972e95c931d754";

    private static final List<ExpectedAsset> EXPECTED = List.of(
        new ExpectedAsset(
            "assets/textures-blocks-iconsets-clay_blue.png-a40a3a248b14f408",
            "textures/blocks/iconsets/CLAY_BLUE.png",
            "src/main/resources/assets/gregtech/textures/blocks/iconsets/CLAY_BLUE.png",
            "blue",
            444,
            "4c2a70debbcf819e5318da77df4d2d58d3a1bb0cfe4b566519e720c46355fe04"
        ),
        new ExpectedAsset(
            "assets/textures-blocks-iconsets-clay_brown.png-7af2e4e247143b41",
            "textures/blocks/iconsets/CLAY_BROWN.png",
            "src/main/resources/assets/gregtech/textures/blocks/iconsets/CLAY_BROWN.png",
            "brown",
            505,
            "da41a22d561d56ab77557c3aba8c8dee8e659dd7fe4fe57db9297a00c96323a0"
        ),
        new ExpectedAsset(
            "assets/textures-blocks-iconsets-clay_white.png-047447d2c44755fc",
            "textures/blocks/iconsets/CLAY_WHITE.png",
            "src/main/resources/assets/gregtech/textures/blocks/iconsets/CLAY_WHITE.png",
            "white",
            413,
            "e39c4fb3660f6c000390c06498a70010ef6f3594b6232b754cb39f891953beb1"
        ),
        new ExpectedAsset(
            "assets/textures-blocks-iconsets-clay_yellow.png-aa897470f7d49c1f",
            "textures/blocks/iconsets/CLAY_YELLOW.png",
            "src/main/resources/assets/gregtech/textures/blocks/iconsets/CLAY_YELLOW.png",
            "yellow",
            428,
            "3fb4ce6729fd5ca99dcd64d7cbf22de82b59caa3e833736fdeb33672b543a67c"
        )
    );

    @Test
    void resolutionContainsOnlyThePinnedFourKeyset() throws Exception {
        JsonObject batch = load("migration/resolutions/045-t128-assets-colored-clay.json");
        assertEquals(1, batch.get("schemaVersion").getAsInt());
        assertEquals("045-t128-assets-colored-clay", batch.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, batch.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals("T128-ASSET-COLORED-CLAY", batch.get("taskId").getAsString());

        List<JsonObject> entries = batch.getAsJsonArray("entries").asList().stream()
            .map(element -> element.getAsJsonObject())
            .toList();
        assertEquals(EXPECTED.size(), entries.size());
        List<String> keys = entries.stream()
            .map(entry -> entry.get("sourceEntryKey").getAsString())
            .toList();
        assertEquals(EXPECTED.stream().map(ExpectedAsset::sourceEntryKey).toList(), keys);
        List<String> coverageKeys = semanticCoverageKeys();
        assertEquals(coverageKeys, keys);
        assertEquals(
            KEYSET_SHA256,
            sha256(String.join("\n", coverageKeys).getBytes(StandardCharsets.UTF_8))
        );

        for (int index = 0; index < EXPECTED.size(); index++) {
            ExpectedAsset expected = EXPECTED.get(index);
            JsonObject entry = entries.get(index);
            assertEquals("MIGRATED", entry.get("resolution").getAsString());
            assertEquals(expected.resolutionTarget(), entry.get("target").getAsString());
            assertEquals("D105", entry.get("decision").getAsString());
            assertTrue(entry.get("evidence").getAsString().contains(expected.sha256()));
            assertEquals(
                List.of(
                    "ColoredClayAssetResolutionLedgerTest",
                    "ColoredClayPitResourcesTest",
                    "GeneratedStarterResourcesTest"
                ),
                entry.getAsJsonArray("testEvidence").asList().stream()
                    .map(element -> element.getAsString())
                    .toList()
            );
        }
    }

    @Test
    void inventoryAndBothAssetSidesMatchThePinnedHashes() throws Exception {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        assertEquals(LEGACY_COMMIT, inventory.get("legacyCommit").getAsString());
        List<JsonObject> assets = inventory.getAsJsonObject("categories")
            .getAsJsonArray("assets").asList().stream()
            .map(element -> element.getAsJsonObject())
            .toList();

        for (ExpectedAsset expected : EXPECTED) {
            JsonObject row = assets.stream()
                .filter(candidate -> expected.sourceEntryKey().equals(
                    candidate.get("entryKey").getAsString()
                ))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                    "Missing asset inventory key " + expected.sourceEntryKey()
                ));
            assertEquals("assets", row.get("category").getAsString());
            assertEquals("asset-file", row.get("kind").getAsString());
            assertEquals(expected.legacyId(), row.get("legacyId").getAsString());
            JsonObject source = row.getAsJsonObject("source");
            assertEquals(expected.legacySourcePath(), source.get("path").getAsString());
            assertEquals(1, source.get("line").getAsInt());
            assertEquals(expected.sha256(), source.get("fileSha256").getAsString());

            byte[] legacy = Files.readAllBytes(ROOT.resolve("legacy-reference")
                .resolve(expected.legacySourcePath()));
            byte[] modern = Files.readAllBytes(ROOT.resolve(expected.modernTexturePath()));
            assertEquals(expected.bytes(), legacy.length);
            assertEquals(expected.bytes(), modern.length);
            assertEquals(expected.sha256(), sha256(legacy));
            assertEquals(expected.sha256(), sha256(modern));
            assertArrayEquals(legacy, modern);
        }
    }

    @Test
    void modernBlockModelsAndClayPitFeaturesConsumeEachResolvedTexture() throws IOException {
        for (ExpectedAsset expected : EXPECTED) {
            JsonObject blockModel = load(
                "neoforge/src/generated/resources/assets/gt6modern/models/block/"
                    + expected.color() + "_clay.json"
            );
            assertEquals(
                expected.textureId(),
                blockModel.getAsJsonObject("textures").get("all").getAsString()
            );

            JsonObject blockstate = load(
                "neoforge/src/generated/resources/assets/gt6modern/blockstates/"
                    + expected.color() + "_clay.json"
            );
            assertEquals(
                expected.textureId(),
                blockstate.getAsJsonObject("variants").getAsJsonObject("")
                    .get("model").getAsString()
            );

            JsonObject configuredFeature = load(
                "neoforge/src/main/resources/data/gt6modern/worldgen/configured_feature/"
                    + expected.color() + "_clay_pit.json"
            );
            assertEquals(
                "gt6modern:" + expected.color() + "_clay",
                configuredFeature.getAsJsonObject("config").get("target_block").getAsString()
            );
        }
    }

    private static JsonObject load(String relative) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relative), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static List<String> semanticCoverageKeys() throws IOException {
        List<String> legacyIds = EXPECTED.stream().map(ExpectedAsset::legacyId).toList();
        return load("migration/generated/semantic-coverage-ledger.json")
            .getAsJsonArray("entries").asList().stream()
            .map(element -> element.getAsJsonObject())
            .filter(row -> legacyIds.contains(row.get("legacyId").getAsString()))
            .map(row -> row.get("sourceEntryKey").getAsString())
            .toList();
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private record ExpectedAsset(
        String sourceEntryKey,
        String legacyId,
        String legacySourcePath,
        String color,
        int bytes,
        String sha256
    ) {
        String textureId() {
            return "gt6modern:block/" + color + "_clay";
        }

        String resolutionTarget() {
            return "assets/gt6modern/textures/block/" + color + "_clay.png";
        }

        String modernTexturePath() {
            return "neoforge/src/main/resources/assets/gt6modern/textures/block/"
                + color + "_clay.png";
        }
    }
}
