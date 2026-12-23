// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks resolution044 to the exact T111-T112 kinetic Steam Engine asset family. */
class T128SteamEngineAssetResolutionTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String LEGACY_PREFIX =
        "src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_steam/";
    private static final String MODERN_PREFIX =
        "neoforge/src/main/resources/assets/gt6modern/textures/block/machine/"
            + "bronze_steam_engine/";
    private static final String TARGET_PREFIX =
        "assets/gt6modern/textures/block/machine/bronze_steam_engine/";
    private static final String RESOURCE_LOCATION_PREFIX =
        "gt6modern:block/machine/bronze_steam_engine/";
    private static final String KEYSET_SHA256 =
        "7b11e6979c20cf0c70faea2ffb86a529f82bf6c8317dafc71c567e77bfc8f1dd";

    private static final Map<String, Asset> ASSETS = assets();
    private static final Set<String> STATIC_MODEL_TEXTURES = Set.of(
        "colored/back.png",
        "colored/engine_hull.png",
        "colored/front.png",
        "colored/side.png",
        "overlay/back.png",
        "overlay/engine_hull.png",
        "overlay/front.png",
        "overlay/side.png"
    );
    private static final Set<String> DYNAMIC_BAND_TEXTURES = Set.of(
        "colored/engine.png",
        "overlay/engine.png"
    );
    private static final Set<String> INTENTIONALLY_PACKAGED_ONLY_TEXTURES = Set.of(
        "colored/cage.png",
        "colored/pipe.png",
        "colored/pipe_side.png",
        "overlay/cage.png",
        "overlay/pipe.png",
        "overlay/pipe_side.png"
    );

    @Test
    void resolutionHasExactLocalKeysetTargetsAndHonestEvidence() throws IOException {
        JsonObject resolution = loadJson("migration/resolutions/044-t128-assets-machine-steam-engine.json");
        assertEquals(1, resolution.get("schemaVersion").getAsInt());
        assertEquals("t128-assets-machine-steam-engine", resolution.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, resolution.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", resolution.get("reviewStatus").getAsString());

        List<JsonObject> entries = resolution.getAsJsonArray("entries").asList().stream()
            .map(element -> element.getAsJsonObject())
            .toList();
        assertEquals(16, entries.size());
        List<String> actualKeys = entries.stream()
            .map(entry -> entry.get("sourceEntryKey").getAsString())
            .toList();
        assertEquals(ASSETS.keySet(), Set.copyOf(actualKeys));
        assertEquals(KEYSET_SHA256, sha256(String.join("\n", actualKeys)));

        entries.forEach(entry -> {
            String key = entry.get("sourceEntryKey").getAsString();
            Asset asset = ASSETS.get(key);
            assertEquals("MIGRATED", entry.get("resolution").getAsString());
            assertEquals(TARGET_PREFIX + asset.relativePath(),
                entry.get("target").getAsString());
            assertTrue(entry.get("decision").getAsString().contains("D059")
                || entry.get("decision").getAsString().contains("D060"));
            assertTrue(entry.get("evidence").getAsString().contains("byte-for-byte"));
            assertTrue(entry.getAsJsonArray("testEvidence").asList().stream()
                .anyMatch(test -> test.getAsString().equals(
                    "T128SteamEngineAssetResolutionTest"
                )));
        });

        INTENTIONALLY_PACKAGED_ONLY_TEXTURES.forEach(relative -> {
            JsonObject entry = entries.stream()
                .filter(candidate -> candidate.get("target").getAsString().equals(
                    TARGET_PREFIX + relative
                ))
                .findFirst()
                .orElseThrow();
            String evidence = entry.get("evidence").getAsString();
            assertTrue(evidence.contains("without claiming current visible use")
                || evidence.contains("not unsupported moving geometry"));
        });
    }

    @Test
    void everyLegacyAndModernAssetMatchesItsFixedSha256() throws IOException {
        assertEquals(16, ASSETS.size());
        for (Asset asset : ASSETS.values()) {
            Path legacy = root().resolve("legacy-reference").resolve(LEGACY_PREFIX)
                .resolve(asset.relativePath());
            Path modern = root().resolve(MODERN_PREFIX).resolve(asset.relativePath());
            assertTrue(Files.isRegularFile(legacy), "Missing pinned legacy asset: " + legacy);
            assertTrue(Files.isRegularFile(modern), "Missing modern asset: " + modern);
            assertEquals(asset.sha256(), sha256(Files.readAllBytes(legacy)));
            assertEquals(asset.sha256(), sha256(Files.readAllBytes(modern)));
        }
    }

    @Test
    void generatedModelsAndDynamicBandRendererBindTheActiveTextureSubset() throws IOException {
        Set<String> referenced = new java.util.HashSet<>();
        for (String state : List.of("stopped", "ready", "running")) {
            JsonObject model = loadJson(
                "neoforge/src/generated/resources/assets/gt6modern/models/block/"
                    + "bronze_steam_engine_" + state + ".json"
            );
            model.getAsJsonObject("textures").entrySet().forEach(texture -> {
                String value = texture.getValue().getAsString();
                if (value.startsWith(RESOURCE_LOCATION_PREFIX)) {
                    referenced.add(
                        value.substring(RESOURCE_LOCATION_PREFIX.length()) + ".png"
                    );
                }
            });
        }
        assertEquals(STATIC_MODEL_TEXTURES, referenced);

        String blockstate = Files.readString(root().resolve(
            "neoforge/src/generated/resources/assets/gt6modern/blockstates/"
                + "bronze_steam_engine.json"
        ), StandardCharsets.UTF_8);
        for (String state : List.of("stopped", "ready", "running")) {
            assertTrue(blockstate.contains("machine_state=" + state));
        }

        String renderer = Files.readString(root().resolve(
            "neoforge/src/main/java/org/gt6modern/neoforge/client/"
                + "BronzeSteamEngineDynamicRenderer.java"
        ), StandardCharsets.UTF_8);
        DYNAMIC_BAND_TEXTURES.forEach(relative ->
            assertTrue(renderer.contains('"' + withoutPng(relative) + '"'))
        );
        assertTrue(renderer.contains(
            "SteamEngineVisualBands.argb(blockEntity.visualEnergyBand())"
        ));

        String bands = Files.readString(root().resolve(
            "neoforge/src/main/java/org/gt6modern/neoforge/machine/"
                + "SteamEngineVisualBands.java"
        ), StandardCharsets.UTF_8);
        assertTrue(bands.contains("BAND_COUNT = 32"));

        String visuals = Files.readString(root().resolve("docs/assets/MACHINE_VISUALS.md"),
            StandardCharsets.UTF_8);
        assertTrue(visuals.contains("does not invent a moving piston, rod, cage or"));
        assertTrue(visuals.contains("pipe animation"));
        INTENTIONALLY_PACKAGED_ONLY_TEXTURES.forEach(relative ->
            assertFalse(referenced.contains(relative))
        );
    }

    @Test
    void generatedCoverageChangesOnlyTheseSixteenRowsToMigrated() throws IOException {
        JsonObject ledger = loadJson("migration/generated/semantic-coverage-ledger.json");
        List<JsonObject> entries = ledger.getAsJsonArray("entries").asList().stream()
            .map(element -> element.getAsJsonObject())
            .filter(entry -> ASSETS.containsKey(entry.get("sourceEntryKey").getAsString()))
            .toList();
        assertEquals(16, entries.size());
        entries.forEach(entry -> {
            Asset asset = ASSETS.get(entry.get("sourceEntryKey").getAsString());
            assertEquals("MIGRATED", entry.get("resolution").getAsString());
            assertEquals(TARGET_PREFIX + asset.relativePath(),
                entry.get("target").getAsString());
            assertEquals("t128-assets-machine-steam-engine",
                entry.get("reviewSource").getAsString());
        });
    }

    private static Map<String, Asset> assets() {
        Map<String, Asset> assets = new LinkedHashMap<>();
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-colored-back.png-6e3a33648c7bf403", "colored/back.png", "9927d1c9d187485779681587e2c0d5cec7198bc29ccfc7e75691730e07a149b5");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-colored-cage.png-ed57f45738540480", "colored/cage.png", "3d4a54bb213bbc6226b531e6a9042fe5b257f62f2d54431807320da438044fe9");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-colored-engine_hull.png-73209fca62ee100f", "colored/engine_hull.png", "5f429b39eb1937c4221e9eeb0a9ae26bc809f8e53f6fc83d81b8dd8587281ebd");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-colored-engine.png-f0ecfaaffeaa979b", "colored/engine.png", "60610dd08ddb67d2475639ae956b34035ca1d5ed6b89cb65f6f586b17b4d6325");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-colored-front.png-ca855ebdda46b338", "colored/front.png", "33bcc0c562a18e2c773a9c6259b7751a7a21029befcc79b89c383de7d779495d");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-colored-pipe_side.png-54f6a975910452ed", "colored/pipe_side.png", "effcbf04624a5de9c693912c061a6cb9737802d8d360d66c593800f558ad4e6c");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-colored-pipe.png-7db2d9e301ea9058", "colored/pipe.png", "4f8004f09dc2ef5f20eca50efd1e691b2650b7b15e173fb95997619f79719332");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-colored-side.png-1dec11777a587611", "colored/side.png", "4f8004f09dc2ef5f20eca50efd1e691b2650b7b15e173fb95997619f79719332");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-overlay-back.png-77dcd843b3abb229", "overlay/back.png", "8dd1d34cc36cd9ddccdc23f6f3be16be70d90337a290bc4a6da997f1f9c64236");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-overlay-cage.png-1eeaacbcc246cbe9", "overlay/cage.png", "9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-overlay-engine_hull.png-c54255567b88eb88", "overlay/engine_hull.png", "9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-overlay-engine.png-2723ad907de2a0f6", "overlay/engine.png", "9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-overlay-front.png-90cd577e15f31ce2", "overlay/front.png", "02fc1d92864f19600bd1abd5bd455bb2ea8932f340050c913a198736e1eca27d");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-overlay-pipe_side.png-c323e2c049a0d047", "overlay/pipe_side.png", "9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-overlay-pipe.png-1291d837691b2141", "overlay/pipe.png", "9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f");
        add(assets, "assets/textures-blocks-machines-engines-kinetic_steam-overlay-side.png-edda147d5d25ccbd", "overlay/side.png", "9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f");
        return Map.copyOf(assets);
    }

    private static void add(Map<String, Asset> assets, String key, String path, String sha256) {
        assets.put(key, new Asset(path, sha256));
    }

    private static String withoutPng(String path) {
        return path.substring(0, path.length() - ".png".length());
    }

    private static JsonObject loadJson(String relative) throws IOException {
        return JsonParser.parseString(Files.readString(root().resolve(relative),
            StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Path root() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }

    private static String sha256(String value) {
        return sha256(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(byte[] bytes) {
        try {
            return java.util.HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(bytes)
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private record Asset(String relativePath, String sha256) {
    }
}
