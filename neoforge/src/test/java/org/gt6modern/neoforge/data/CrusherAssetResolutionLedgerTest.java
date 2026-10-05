// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** T128 guard for the 26 pinned Crusher resources closed by resolution 043. */
class CrusherAssetResolutionLedgerTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        Assumptions.assumeTrue(Files.isDirectory(repositoryRoot().resolve("legacy-reference/src")),
            "legacy-reference sources not present; skipping legacy re-derivation test");
    }
    private static final String BATCH_ID = "043-t128-assets-machine-crusher";
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String LEGACY_ID_PREFIX =
        "textures/blocks/machines/basicmachines/crusher/";
    private static final String TARGET_PREFIX =
        "assets/gt6modern/textures/block/machine/crusher/";
    private static final String MODEL_TEXTURE_PREFIX =
        "gt6modern:block/machine/crusher/";
    private static final String SOURCE_KEYSET_SHA256 =
        "ec45e6262b2c6f2ce50eae5ae8d30fb47e8ee146f7eef6d290ac948a310bdbf7";
    private static final String NORMALIZED_MCMETA_SHA256 =
        "920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891";
    private static final Set<String> TEST_EVIDENCE = Set.of(
        "CrusherAssetResolutionLedgerTest",
        "GeneratedStarterResourcesTest",
        "MachineVisualStateTest"
    );

    /**
     * Canonical T128 selector order used for the source-key digest. This is local to
     * resolution 043 and deliberately does not lock any global ledger aggregate.
     */
    private static final List<Asset> ASSETS = List.of(
        asset("colored/back.png", "db9560d38648fee70a0c8618e793d5c262cb269a408af0fdba99518343e4372e"),
        asset("colored/bottom.png", "db9560d38648fee70a0c8618e793d5c262cb269a408af0fdba99518343e4372e"),
        asset("colored/front.png", "db9560d38648fee70a0c8618e793d5c262cb269a408af0fdba99518343e4372e"),
        asset("colored/left.png", "db9560d38648fee70a0c8618e793d5c262cb269a408af0fdba99518343e4372e"),
        asset("colored/right.png", "db9560d38648fee70a0c8618e793d5c262cb269a408af0fdba99518343e4372e"),
        asset("colored/top.png", "db9560d38648fee70a0c8618e793d5c262cb269a408af0fdba99518343e4372e"),
        asset("overlay_active/back.png", "79587c544b954621e675e9da925d6f5bf9bcacfd7a2a4c6bbab7c8933b75df09"),
        asset("overlay_active/bottom.png", "c7a4765d842b42d645ebce6eb0848c4d792d44f87117b02399520f299027cfc3"),
        asset("overlay_active/front.png", "84e4deec9a2653627feb48946343b839d73709d8614f57adf1d3a19001ae12c3"),
        asset("overlay_active/front.png.mcmeta", "920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891"),
        asset("overlay_active/left.png", "02fc1d92864f19600bd1abd5bd455bb2ea8932f340050c913a198736e1eca27d"),
        asset("overlay_active/right.png", "02fc1d92864f19600bd1abd5bd455bb2ea8932f340050c913a198736e1eca27d"),
        asset("overlay_active/top.png", "a8ebffe7a5f7e4fe6b9cb606d0142372441bac9cba5b32b7be456a6bef4e241a"),
        asset("overlay_running/back.png", "79587c544b954621e675e9da925d6f5bf9bcacfd7a2a4c6bbab7c8933b75df09"),
        asset("overlay_running/bottom.png", "c7a4765d842b42d645ebce6eb0848c4d792d44f87117b02399520f299027cfc3"),
        asset("overlay_running/front.png", "8b1448355e209cb60c894b42b564302bd12b5f960738c89eb022fca01667694b"),
        asset("overlay_running/front.png.mcmeta", "920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891"),
        asset("overlay_running/left.png", "02fc1d92864f19600bd1abd5bd455bb2ea8932f340050c913a198736e1eca27d"),
        asset("overlay_running/right.png", "02fc1d92864f19600bd1abd5bd455bb2ea8932f340050c913a198736e1eca27d"),
        asset("overlay_running/top.png", "a8ebffe7a5f7e4fe6b9cb606d0142372441bac9cba5b32b7be456a6bef4e241a"),
        asset("overlay/back.png", "79587c544b954621e675e9da925d6f5bf9bcacfd7a2a4c6bbab7c8933b75df09"),
        asset("overlay/bottom.png", "c7a4765d842b42d645ebce6eb0848c4d792d44f87117b02399520f299027cfc3"),
        asset("overlay/front.png", "8306618d4de778652178fb8761174baeebbefb8bae4c80b61598618af6ae7fd0"),
        asset("overlay/left.png", "02fc1d92864f19600bd1abd5bd455bb2ea8932f340050c913a198736e1eca27d"),
        asset("overlay/right.png", "02fc1d92864f19600bd1abd5bd455bb2ea8932f340050c913a198736e1eca27d"),
        asset("overlay/top.png", "a8ebffe7a5f7e4fe6b9cb606d0142372441bac9cba5b32b7be456a6bef4e241a")
    );

    @Test
    void resolution043ClosesExactlyThePinnedCrusherAssetKeyset() throws IOException {
        Path root = repositoryRoot();
        JsonObject resolution = json(root.resolve(
            "migration/resolutions/043-t128-assets-machine-crusher.json"
        ));
        assertEquals(1, resolution.get("schemaVersion").getAsInt());
        assertEquals(BATCH_ID, resolution.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, resolution.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", resolution.get("reviewStatus").getAsString());
        assertEquals(26, resolution.get("scopeEntryCount").getAsInt());
        assertEquals(26, resolution.get("terminalEntryCount").getAsInt());

        JsonArray entries = resolution.getAsJsonArray("entries");
        assertEquals(ASSETS.size(), entries.size());
        List<String> sourceKeys = new ArrayList<>();
        for (int index = 0; index < ASSETS.size(); index++) {
            Asset asset = ASSETS.get(index);
            JsonObject entry = entries.get(index).getAsJsonObject();
            sourceKeys.add(entry.get("sourceEntryKey").getAsString());
            assertEquals("MIGRATED", entry.get("resolution").getAsString());
            assertEquals(TARGET_PREFIX + asset.relativePath(), entry.get("target").getAsString());
            assertEquals("D059", entry.get("decision").getAsString());
            assertTrue(entry.get("evidence").getAsString().contains(asset.inventorySha256()));
            if (asset.isMetadata()) {
                assertTrue(entry.get("evidence").getAsString().contains(NORMALIZED_MCMETA_SHA256));
            }
            assertEquals(TEST_EVIDENCE, strings(entry.getAsJsonArray("testEvidence")));
        }
        assertEquals(SOURCE_KEYSET_SHA256, sha256(String.join("\n", sourceKeys).getBytes(
            StandardCharsets.UTF_8
        )));

        JsonObject inventory = json(root.resolve("migration/generated/legacy-inventory.json"));
        Map<String, JsonObject> inventoryByLegacyId = new LinkedHashMap<>();
        for (JsonElement element : inventory.getAsJsonObject("categories").getAsJsonArray("assets")) {
            JsonObject entry = element.getAsJsonObject();
            String legacyId = entry.get("legacyId").getAsString();
            if (legacyId.startsWith(LEGACY_ID_PREFIX)) {
                inventoryByLegacyId.put(legacyId, entry);
            }
        }
        assertEquals(ASSETS.size(), inventoryByLegacyId.size());
        for (int index = 0; index < ASSETS.size(); index++) {
            Asset asset = ASSETS.get(index);
            JsonObject inventoryEntry = inventoryByLegacyId.get(LEGACY_ID_PREFIX + asset.relativePath());
            assertTrue(inventoryEntry != null, "Missing inventory row: " + asset.relativePath());
            assertEquals(sourceKeys.get(index), inventoryEntry.get("entryKey").getAsString());
            JsonObject source = inventoryEntry.getAsJsonObject("source");
            assertEquals(1, source.get("line").getAsInt());
            assertEquals(asset.inventorySha256(), source.get("fileSha256").getAsString());
            assertEquals(
                "src/main/resources/assets/gregtech/" + LEGACY_ID_PREFIX + asset.relativePath(),
                source.get("path").getAsString()
            );
        }

        JsonObject ledger = json(root.resolve("migration/generated/semantic-coverage-ledger.json"));
        List<JsonObject> batchRows = new ArrayList<>();
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.has("reviewSource") && BATCH_ID.equals(entry.get("reviewSource").getAsString())) {
                batchRows.add(entry);
            }
        }
        assertEquals(26, batchRows.size());
        assertEquals(
            Set.copyOf(sourceKeys),
            batchRows.stream().map(row -> row.get("sourceEntryKey").getAsString())
                .collect(Collectors.toSet())
        );
        for (JsonObject row : batchRows) {
            assertEquals("assets", row.get("category").getAsString());
            assertEquals("MIGRATED", row.get("resolution").getAsString());
            assertEquals("D059", row.get("decision").getAsString());
        }
    }

    @Test
    void pinnedAndModernCrusherTreesPreserveBinaryPngsAndCanonicalMetadata()
            throws IOException {
        Path root = repositoryRoot();
        Path legacyRoot = root.resolve(
            "legacy-reference/src/main/resources/assets/gregtech/" + LEGACY_ID_PREFIX
        );
        Path modernRoot = root.resolve(
            "neoforge/src/main/resources/" + TARGET_PREFIX
        );
        Set<String> expected = ASSETS.stream().map(Asset::relativePath).collect(Collectors.toSet());
        assertEquals(expected, relativeFiles(legacyRoot));
        assertEquals(expected, relativeFiles(modernRoot));

        for (Asset asset : ASSETS) {
            byte[] legacy = Files.readAllBytes(legacyRoot.resolve(asset.relativePath()));
            byte[] modern = Files.readAllBytes(modernRoot.resolve(asset.relativePath()));
            if (asset.isMetadata()) {
                byte[] normalizedLegacy = normalizeLf(legacy);
                byte[] normalizedModern = normalizeLf(modern);
                assertArrayEquals(
                    normalizedLegacy,
                    normalizedModern,
                    "Canonical metadata drifted: " + asset.relativePath()
                );
                assertEquals(NORMALIZED_MCMETA_SHA256, sha256(normalizedLegacy));
                assertEquals(NORMALIZED_MCMETA_SHA256, sha256(normalizedModern));
                JsonObject legacyJson = JsonParser.parseString(
                    new String(normalizedLegacy, StandardCharsets.UTF_8)
                ).getAsJsonObject();
                JsonObject modernJson = JsonParser.parseString(
                    new String(normalizedModern, StandardCharsets.UTF_8)
                ).getAsJsonObject();
                assertEquals(legacyJson, modernJson);
                assertEquals(
                    2,
                    modernJson.getAsJsonObject("animation").get("frametime").getAsInt()
                );
            } else {
                assertArrayEquals(legacy, modern, "Modern bytes drifted: " + asset.relativePath());
                assertEquals(
                    asset.inventorySha256(),
                    sha256(legacy),
                    "Legacy SHA drifted: " + asset.relativePath()
                );
                assertEquals(
                    asset.inventorySha256(),
                    sha256(modern),
                    "Modern SHA drifted: " + asset.relativePath()
                );
            }
        }
    }

    @Test
    void crusherStateModelsConsumeEveryLockedPngAndBothAnimationMetadataFiles()
            throws IOException {
        Path root = repositoryRoot();
        Path models = root.resolve("neoforge/src/generated/resources/assets/gt6modern/models/block");
        Map<String, String> stateOverlays = Map.of(
            "idle", "overlay",
            "processing", "overlay_active",
            "output_blocked", "overlay_running"
        );
        Set<String> allReferencedPngs = new LinkedHashSet<>();
        for (Map.Entry<String, String> state : stateOverlays.entrySet()) {
            JsonObject model = json(models.resolve("kinetic_crusher_" + state.getKey() + ".json"));
            Set<String> referenced = new LinkedHashSet<>();
            for (Map.Entry<String, JsonElement> texture : model.getAsJsonObject("textures").entrySet()) {
                String value = texture.getValue().getAsString();
                if (value.startsWith(MODEL_TEXTURE_PREFIX)) {
                    referenced.add(value.substring(MODEL_TEXTURE_PREFIX.length()) + ".png");
                }
            }
            Set<String> expected = new LinkedHashSet<>();
            for (String face : List.of("bottom", "top", "front", "back", "left", "right")) {
                expected.add("colored/" + face + ".png");
                expected.add(state.getValue() + "/" + face + ".png");
            }
            assertEquals(expected, referenced, "Texture binding drifted for " + state.getKey());
            allReferencedPngs.addAll(referenced);
        }
        assertEquals(
            ASSETS.stream().map(Asset::relativePath).filter(path -> path.endsWith(".png"))
                .collect(Collectors.toSet()),
            allReferencedPngs
        );

        Path modernRoot = root.resolve("neoforge/src/main/resources/" + TARGET_PREFIX);
        for (String directory : List.of("overlay_active", "overlay_running")) {
            assertTrue(allReferencedPngs.contains(directory + "/front.png"));
            JsonObject metadata = json(modernRoot.resolve(directory + "/front.png.mcmeta"));
            assertEquals(Set.of("animation"), metadata.keySet());
            assertEquals(2, metadata.getAsJsonObject("animation").get("frametime").getAsInt());
        }

        JsonObject variants = json(root.resolve(
            "neoforge/src/generated/resources/assets/gt6modern/blockstates/kinetic_crusher.json"
        )).getAsJsonObject("variants");
        assertEquals(12, variants.size());
        for (String facing : List.of("east", "north", "south", "west")) {
            for (String state : stateOverlays.keySet()) {
                String key = "facing=" + facing + ",machine_state=" + state;
                assertEquals(
                    "gt6modern:block/kinetic_crusher_" + state,
                    variants.getAsJsonObject(key).get("model").getAsString(),
                    key
                );
            }
        }
    }

    private static Asset asset(String relativePath, String sha256) {
        return new Asset(relativePath, sha256);
    }

    private static JsonObject json(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
            .getAsJsonObject();
    }

    private static Set<String> strings(JsonArray values) {
        Set<String> result = new LinkedHashSet<>();
        for (JsonElement value : values) {
            result.add(value.getAsString());
        }
        return result;
    }

    private static Set<String> relativeFiles(Path root) throws IOException {
        try (var paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile)
                .map(root::relativize)
                .map(path -> path.toString().replace('\\', '/'))
                .collect(Collectors.toSet());
        }
    }

    private static byte[] normalizeLf(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8)
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .getBytes(StandardCharsets.UTF_8);
    }

    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("legacy-reference"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate repository root");
    }

    private static String sha256(byte[] bytes) {
        try {
            return java.util.HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(bytes)
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError("SHA-256 is required by Java 21", exception);
        }
    }

    private record Asset(String relativePath, String inventorySha256) {
        boolean isMetadata() {
            return relativePath.endsWith(".mcmeta");
        }
    }
}
