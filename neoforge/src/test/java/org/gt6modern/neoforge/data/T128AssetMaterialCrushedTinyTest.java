// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

/** Local T128 guard for the six D087 crushed-tiny material texture assets. */
class T128AssetMaterialCrushedTinyTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        Assumptions.assumeTrue(Files.isDirectory(repositoryRoot().resolve("legacy-reference/src")),
            "legacy-reference sources not present; skipping legacy re-derivation test");
    }
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String KEYSET_SHA256 =
        "03006de4a19e4c46e33182d9c027d92a70b55cfbb9d28fa8c22153aeaf240461";
    private static final List<Asset> ASSETS = List.of(
        asset(
            "assets/textures-items-materialicons-copper-crushedtiny_overlay.png-76d6af2ef0f656da",
            "COPPER", "crushedTiny_OVERLAY.png", "copper", "crushed_tiny_overlay.png",
            "e1fcc7603d828a6f91d383001aa64e006c66f633c9d4eb7b5dfbfae3b9dbc5f0",
            "copper_crushed_tiny", "layer1"
        ),
        asset(
            "assets/textures-items-materialicons-copper-crushedtiny.png-79b7b71f72959210",
            "COPPER", "crushedTiny.png", "copper", "crushed_tiny.png",
            "d223429ccf19af6bd7264a3273b6e886c96ad8d8ed2c8e20796ae6ad22230828",
            "copper_crushed_tiny", "layer0"
        ),
        asset(
            "assets/textures-items-materialicons-metallic-crushedtiny_overlay.png-7a4c83d142d8ed62",
            "METALLIC", "crushedTiny_OVERLAY.png", "metallic", "crushed_tiny_overlay.png",
            "e1fcc7603d828a6f91d383001aa64e006c66f633c9d4eb7b5dfbfae3b9dbc5f0",
            "iron_crushed_tiny", "layer1"
        ),
        asset(
            "assets/textures-items-materialicons-metallic-crushedtiny.png-3739405fd79da776",
            "METALLIC", "crushedTiny.png", "metallic", "crushed_tiny.png",
            "d223429ccf19af6bd7264a3273b6e886c96ad8d8ed2c8e20796ae6ad22230828",
            "iron_crushed_tiny", "layer0"
        ),
        asset(
            "assets/textures-items-materialicons-shiny-crushedtiny_overlay.png-8c9ebc1782da10af",
            "SHINY", "crushedTiny_OVERLAY.png", "shiny", "crushed_tiny_overlay.png",
            "e1fcc7603d828a6f91d383001aa64e006c66f633c9d4eb7b5dfbfae3b9dbc5f0",
            "gold_crushed_tiny", "layer1"
        ),
        asset(
            "assets/textures-items-materialicons-shiny-crushedtiny.png-772bbfdfc5256b6c",
            "SHINY", "crushedTiny.png", "shiny", "crushed_tiny.png",
            "d223429ccf19af6bd7264a3273b6e886c96ad8d8ed2c8e20796ae6ad22230828",
            "gold_crushed_tiny", "layer0"
        )
    );

    @Test
    void resolution041OwnsExactlyTheSixReviewedD087AssetKeys() throws IOException {
        Path root = repositoryRoot();
        JsonObject batch = readJson(root.resolve(
            "migration/resolutions/041-t128-assets-material-crushed-tiny.json"
        ));
        assertEquals(1, batch.get("schemaVersion").getAsInt());
        assertEquals("t128-assets-material-crushed-tiny", batch.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, batch.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());

        JsonArray entries = batch.getAsJsonArray("entries");
        assertEquals(ASSETS.size(), entries.size());
        List<String> actualKeys = new ArrayList<>();
        for (int index = 0; index < ASSETS.size(); index++) {
            Asset asset = ASSETS.get(index);
            JsonObject entry = entries.get(index).getAsJsonObject();
            actualKeys.add(entry.get("sourceEntryKey").getAsString());
            assertEquals(asset.sourceEntryKey(), entry.get("sourceEntryKey").getAsString());
            assertEquals("MIGRATED", entry.get("resolution").getAsString());
            assertEquals(asset.target(), entry.get("target").getAsString());
            assertEquals("D087", entry.get("decision").getAsString());
            assertTrue(entry.get("evidence").getAsString().contains(asset.sha256()));
            assertEquals(
                List.of("T128AssetMaterialCrushedTinyTest"),
                entry.getAsJsonArray("testEvidence").asList().stream()
                    .map(element -> element.getAsString()).toList()
            );
        }
        assertEquals(
            KEYSET_SHA256,
            sha256(String.join("\n", actualKeys).getBytes(StandardCharsets.UTF_8)),
            "resolution041 keyset/order changed"
        );
    }

    @Test
    void semanticLedgerSelectionMatchesSixExactPinnedLegacyCopiesAtSourceLineOne()
            throws IOException {
        Path root = repositoryRoot();
        JsonObject ledger = readJson(root.resolve(
            "migration/generated/semantic-coverage-ledger.json"
        ));
        assertEquals(LEGACY_COMMIT, ledger.get("legacyCommit").getAsString());
        Map<String, JsonObject> ledgerByKey = new LinkedHashMap<>();
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.get("category").getAsString().equals("assets")) {
                ledgerByKey.put(entry.get("sourceEntryKey").getAsString(), entry);
            }
        }

        JsonObject inventory = readJson(root.resolve("migration/generated/legacy-inventory.json"));
        assertEquals(LEGACY_COMMIT, inventory.get("legacyCommit").getAsString());
        Map<String, JsonObject> inventoryByKey = new LinkedHashMap<>();
        for (var element : inventory.getAsJsonObject("categories").getAsJsonArray("assets")) {
            JsonObject entry = element.getAsJsonObject();
            inventoryByKey.put(entry.get("entryKey").getAsString(), entry);
        }

        for (Asset asset : ASSETS) {
            JsonObject ledgerEntry = ledgerByKey.get(asset.sourceEntryKey());
            assertNotNull(
                ledgerEntry,
                "Missing selected semantic-ledger source key: " + asset.sourceEntryKey()
            );
            assertEquals("assets", ledgerEntry.get("category").getAsString());
            assertEquals(asset.legacyId(), ledgerEntry.get("legacyId").getAsString());
            assertEquals(1, ledgerEntry.get("sourceLine").getAsInt());
            assertEquals("MIGRATED", ledgerEntry.get("resolution").getAsString());
            assertEquals(asset.target(), ledgerEntry.get("target").getAsString());
            assertEquals("D087", ledgerEntry.get("decision").getAsString());
            assertEquals(
                "t128-assets-material-crushed-tiny",
                ledgerEntry.get("reviewSource").getAsString()
            );

            // The semantic ledger deliberately omits whole-file digests. Lock the
            // corresponding T120 inventory digest separately from the source-key selection.
            JsonObject inventoryEntry = inventoryByKey.get(asset.sourceEntryKey());
            assertNotNull(inventoryEntry, "Missing T120 asset key: " + asset.sourceEntryKey());
            assertEquals("assets", inventoryEntry.get("category").getAsString());
            assertEquals(asset.legacyId(), inventoryEntry.get("legacyId").getAsString());
            JsonObject source = inventoryEntry.getAsJsonObject("source");
            assertEquals(1, source.get("line").getAsInt());
            assertEquals(asset.sha256(), source.get("fileSha256").getAsString());

            Path legacy = root.resolve("legacy-reference/src/main/resources/assets/gregtech")
                .resolve(asset.legacyPath());
            Path modern = root.resolve("neoforge/src/main/resources/assets/gt6modern")
                .resolve(asset.modernPath());
            assertTrue(Files.isRegularFile(legacy), "Missing pinned legacy asset: " + legacy);
            assertTrue(Files.isRegularFile(modern), "Missing modern asset: " + modern);
            byte[] legacyBytes = Files.readAllBytes(legacy);
            byte[] modernBytes = Files.readAllBytes(modern);
            assertArrayEquals(legacyBytes, modernBytes, "Modern copy drift: " + asset.target());
            assertEquals(asset.sha256(), sha256(legacyBytes));
            assertEquals(asset.sha256(), sha256(modernBytes));
        }
    }

    @Test
    void crushedTinyFormAndGeneratedModelsSelectOnlyTheSixLockedTargets() throws IOException {
        assertEquals(
            "gt6modern:item/material_family/metallic/crushedtiny",
            StarterMaterialTextureCatalog.itemTexture(
                StarterMaterials.IRON, StarterMaterialForms.CRUSHED_TINY
            ).toString()
        );
        assertEquals(
            "gt6modern:item/material_family/copper/crushedtiny",
            StarterMaterialTextureCatalog.itemTexture(
                StarterMaterials.COPPER, StarterMaterialForms.CRUSHED_TINY
            ).toString()
        );
        assertEquals(
            "gt6modern:item/material_family/shiny/crushedtiny",
            StarterMaterialTextureCatalog.itemTexture(
                StarterMaterials.GOLD, StarterMaterialForms.CRUSHED_TINY
            ).toString()
        );

        Path models = repositoryRoot().resolve(
            "neoforge/src/generated/resources/assets/gt6modern/models/item"
        );
        for (Asset asset : ASSETS) {
            JsonObject model = readJson(models.resolve(asset.model() + ".json"));
            assertEquals("neoforge:item_layers", model.get("loader").getAsString());
            assertEquals(
                asset.modelTexture(),
                model.getAsJsonObject("textures").get(asset.layer()).getAsString(),
                "Generated CRUSHED_TINY model no longer consumes the locked target"
            );
        }
    }

    private static Asset asset(
        String sourceEntryKey,
        String legacyFamily,
        String legacyFile,
        String modernFamily,
        String modernFile,
        String sha256,
        String model,
        String layer
    ) {
        return new Asset(
            sourceEntryKey,
            "textures/items/materialicons/" + legacyFamily + "/" + legacyFile,
            "textures/items/materialicons/" + legacyFamily + "/" + legacyFile,
            "textures/item/material/" + modernFamily + "/" + modernFile,
            sha256,
            model,
            layer,
            "assets/gt6modern/textures/item/material/" + modernFamily + "/" + modernFile,
            "gt6modern:item/material_family/" + modernFamily + "/"
                + modernFile.substring(0, modernFile.length() - ".png".length())
                    .replace("crushed_tiny", "crushedtiny")
        );
    }

    private static JsonObject readJson(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static Path repositoryRoot() {
        String configured = System.getProperty("gt6modern.repoRoot");
        assertNotNull(configured, "Gradle must provide gt6modern.repoRoot");
        return Path.of(configured);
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

    private record Asset(
        String sourceEntryKey,
        String legacyId,
        String legacyPath,
        String modernPath,
        String sha256,
        String model,
        String layer,
        String target,
        String modelTexture
    ) {
    }
}
