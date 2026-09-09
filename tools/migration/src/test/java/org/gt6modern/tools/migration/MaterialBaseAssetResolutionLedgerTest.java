// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static java.util.Map.entry;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Locks resolution 039 to the exact byte-identical, production-used T110 item templates. */
class MaterialBaseAssetResolutionLedgerTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));
    private static final String BATCH_ID = "039-t128-assets-material-base";
    private static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String KEYSET_SHA256 =
        "8a8624802f1059fbd680669be565da52349bdbd70378f6d41a3fcee559fb117a";
    private static final Pattern LEGACY_ID = Pattern.compile(
        "^textures/items/materialicons/(METALLIC|COPPER|SHINY)/"
            + "(crushed|dust|dustSmall|dustTiny|ingot|nugget)(_OVERLAY)?\\.png$"
    );
    private static final Set<String> TEST_EVIDENCE = Set.of(
        "MaterialBaseAssetResolutionLedgerTest",
        "StarterMaterialTextureCatalogTest",
        "GeneratedStarterResourcesTest"
    );
    private static final Map<String, String> EXPECTED_SHA256_BY_RESOURCE_ID = Map.ofEntries(
        entry("gt6modern:item/material/copper/crushed_overlay", "42f6a19b09f828648ba417a155c36b41b5a1025c5cd75ba9aa035cce7c8203c2"),
        entry("gt6modern:item/material/copper/crushed", "8ac9a306d27947001fa4eaa004693b8720580e5eb7a038378eb0e5c0d94b7bd2"),
        entry("gt6modern:item/material/copper/dust_overlay", "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510"),
        entry("gt6modern:item/material/copper/dust", "48348804354d5eeab7046ef60b63d1a7481785a09792f37e92e09015bff414c2"),
        entry("gt6modern:item/material/copper/small_dust_overlay", "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510"),
        entry("gt6modern:item/material/copper/small_dust", "dfa6ae381743bc43947869dd56325b315c08f38f2228b7dba5f848e74d8696e3"),
        entry("gt6modern:item/material/copper/tiny_dust_overlay", "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510"),
        entry("gt6modern:item/material/copper/tiny_dust", "8d4a526a3a2a64abd4b58dbc32501fe5827a5ab5175275f19469e7db0d24530e"),
        entry("gt6modern:item/material/copper/ingot_overlay", "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510"),
        entry("gt6modern:item/material/copper/ingot", "52d59351dad1ed9891fb5dfdb915f33dbb4002b58f7947c1716c5d65b9c12cc5"),
        entry("gt6modern:item/material/copper/nugget_overlay", "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510"),
        entry("gt6modern:item/material/copper/nugget", "35cb46c66b84758bc2dec56402f6e2456d518da54b2b8c63235d697c81c3f83a"),
        entry("gt6modern:item/material/metallic/crushed_overlay", "42f6a19b09f828648ba417a155c36b41b5a1025c5cd75ba9aa035cce7c8203c2"),
        entry("gt6modern:item/material/metallic/crushed", "8ac9a306d27947001fa4eaa004693b8720580e5eb7a038378eb0e5c0d94b7bd2"),
        entry("gt6modern:item/material/metallic/dust_overlay", "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510"),
        entry("gt6modern:item/material/metallic/dust", "48348804354d5eeab7046ef60b63d1a7481785a09792f37e92e09015bff414c2"),
        entry("gt6modern:item/material/metallic/small_dust_overlay", "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510"),
        entry("gt6modern:item/material/metallic/small_dust", "dfa6ae381743bc43947869dd56325b315c08f38f2228b7dba5f848e74d8696e3"),
        entry("gt6modern:item/material/metallic/tiny_dust_overlay", "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510"),
        entry("gt6modern:item/material/metallic/tiny_dust", "8d4a526a3a2a64abd4b58dbc32501fe5827a5ab5175275f19469e7db0d24530e"),
        entry("gt6modern:item/material/metallic/ingot_overlay", "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510"),
        entry("gt6modern:item/material/metallic/ingot", "67d090abbb60bae7215e6c42e3ff7e36f9f099842ee6ebaae476134bcd299ee8"),
        entry("gt6modern:item/material/metallic/nugget_overlay", "6c34b65e82b634baf68ee538e487fbf0753e6f7642963bbe28afc2af589cb510"),
        entry("gt6modern:item/material/metallic/nugget", "35cb46c66b84758bc2dec56402f6e2456d518da54b2b8c63235d697c81c3f83a"),
        entry("gt6modern:item/material/shiny/crushed_overlay", "42f6a19b09f828648ba417a155c36b41b5a1025c5cd75ba9aa035cce7c8203c2"),
        entry("gt6modern:item/material/shiny/crushed", "8ac9a306d27947001fa4eaa004693b8720580e5eb7a038378eb0e5c0d94b7bd2"),
        entry("gt6modern:item/material/shiny/dust_overlay", "90a0b61029bb55b04339a737980128cacbd655fc3a80d7d6a944a543fa7dba45"),
        entry("gt6modern:item/material/shiny/dust", "da34f75bb9994e5f008b42c4120edc4a2d0c0910c5d119be34cc23e400400751"),
        entry("gt6modern:item/material/shiny/small_dust_overlay", "ccbf9304a619b43191f923c91b71f4ffe20ad52253ece8a38fb603241f32afd3"),
        entry("gt6modern:item/material/shiny/small_dust", "d143eb60c51be9d34d323fd61e61f4b105cc2c6ceeb43a4b756ffb9618c5110b"),
        entry("gt6modern:item/material/shiny/tiny_dust_overlay", "a030139084aa64bb559ace5014d92800529d9795e94cbfc6d0f6d48d7976d95c"),
        entry("gt6modern:item/material/shiny/tiny_dust", "ce93376df3327c62f934b9c4979f4236d28c4e9c402ca82621ecd32bfc247346"),
        entry("gt6modern:item/material/shiny/ingot_overlay", "8b3a73552fee59f3ad7f42e3dcc3577b4aa87ae9dc309265ea91d921ccc448e4"),
        entry("gt6modern:item/material/shiny/ingot", "48c6cd3ffb2570da277a798fc58977418a2737a124a69627cbbf88dcb135b74c"),
        entry("gt6modern:item/material/shiny/nugget_overlay", "519b6a07fe5d29c3590b92bd4d8b1b6bab862faff5c3654862dc212696fb89e1"),
        entry("gt6modern:item/material/shiny/nugget", "88912895ac085ce25f9024e58865d80d2106ce891a5389a4b238efe47aee7d41")
    );

    @Test
    void semanticLedgerContainsExactlyTheClaimedThirtySixAssets() throws IOException {
        List<Asset> assets = scopedAssets();
        assertEquals(36, assets.size());
        assertEquals(expectedTargets(), targets(assets));
        assertEquals(
            KEYSET_SHA256,
            sha256(String.join("\n", assets.stream().map(Asset::sourceEntryKey).toList())
                .getBytes(StandardCharsets.UTF_8))
        );
        assets.forEach(asset -> assertEquals("MIGRATED", asset.resolution()));
    }

    @Test
    void resolution039ContainsOnlyExactMigratedTargetsAndEvidence() throws IOException {
        List<Asset> assets = scopedAssets();
        List<String> expectedOrder = assets.stream().map(Asset::sourceEntryKey).toList();
        Map<String, Asset> expectedByKey = new HashMap<>();
        assets.forEach(asset -> expectedByKey.put(asset.sourceEntryKey(), asset));

        JsonObject batch = load("migration/resolutions/039-t128-assets-material-base.json");
        assertEquals(BATCH_ID, batch.get("batchId").getAsString());
        assertEquals(LEGACY_COMMIT, batch.get("legacyCommit").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals(36, batch.get("scopeEntryCount").getAsInt());
        assertEquals(36, batch.get("terminalEntryCount").getAsInt());

        JsonArray entries = batch.getAsJsonArray("entries");
        assertEquals(36, entries.size());
        List<String> order = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (JsonElement element : entries) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            order.add(key);
            assertTrue(seen.add(key), "duplicate resolution key: " + key);
            Asset expected = expectedByKey.get(key);
            assertNotNull(expected, "out-of-scope resolution: " + key);
            assertEquals("MIGRATED", row.get("resolution").getAsString());
            assertEquals(expected.target(), row.get("target").getAsString());
            assertEquals("D058", row.get("decision").getAsString());
            assertEquals(TEST_EVIDENCE, strings(row.getAsJsonArray("testEvidence")));
            String evidence = row.get("evidence").getAsString();
            assertTrue(evidence.contains(
                EXPECTED_SHA256_BY_RESOURCE_ID.get(resourceId(expected.target()))
            ));
            assertTrue(evidence.contains(expected.sourcePath()));
            assertTrue(evidence.contains(modernRelativePath(expected.target())));
            assertTrue(evidence.contains("tracked generated item models reference it"));
        }
        assertEquals(expectedOrder, order);
        assertEquals(expectedByKey.keySet(), seen);
    }

    @Test
    void everyLegacyAndModernFileHasTheLockedShaAndATrackedModelConsumer()
        throws IOException {
        Set<String> usedTextures = generatedItemModelTextures();
        for (Asset asset : scopedAssets()) {
            String resourceId = resourceId(asset.target());
            String expectedSha = EXPECTED_SHA256_BY_RESOURCE_ID.get(resourceId);
            assertNotNull(expectedSha);
            Path legacy = ROOT.resolve("legacy-reference").resolve(asset.sourcePath());
            Path modern = ROOT.resolve(modernRelativePath(asset.target()));
            assertEquals(expectedSha, sha256(Files.readAllBytes(legacy)), "legacy " + asset.target());
            assertEquals(expectedSha, sha256(Files.readAllBytes(modern)), "modern " + asset.target());
            String presentationResource = presentationResourceId(resourceId);
            Path presentation = ROOT.resolve(modernRelativePath(resourceTarget(presentationResource)));
            assertEquals(expectedSha, sha256(Files.readAllBytes(presentation)),
                "presentation " + presentationResource);
            assertTrue(usedTextures.contains(presentationResource),
                "no model uses " + presentationResource);
        }
        assertEquals(
            36,
            EXPECTED_SHA256_BY_RESOURCE_ID.keySet().stream()
                .map(MaterialBaseAssetResolutionLedgerTest::presentationResourceId)
                .filter(usedTextures::contains).count()
        );
    }

    @Test
    void generatedLedgerChangesExactlyTheThirtySixClaimedRows() throws IOException {
        Map<String, Asset> expectedByKey = new HashMap<>();
        scopedAssets().forEach(asset -> expectedByKey.put(asset.sourceEntryKey(), asset));
        Map<String, JsonObject> actualByKey = new HashMap<>();
        for (JsonElement element : load("migration/generated/semantic-coverage-ledger.json")
                .getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            if (expectedByKey.containsKey(key)) {
                actualByKey.put(key, row);
            }
        }
        assertEquals(36, actualByKey.size());
        expectedByKey.forEach((key, asset) -> {
            JsonObject row = actualByKey.get(key);
            assertNotNull(row);
            assertEquals("MIGRATED", row.get("resolution").getAsString());
            assertEquals(asset.target(), row.get("target").getAsString());
            assertEquals("D058", row.get("decision").getAsString());
            assertEquals(BATCH_ID, row.get("reviewSource").getAsString());
        });
    }

    private static List<Asset> scopedAssets() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        assertEquals(LEGACY_COMMIT, ledger.get("legacyCommit").getAsString());
        List<Asset> assets = new ArrayList<>();
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (!"assets".equals(row.get("category").getAsString())) {
                continue;
            }
            String legacyId = row.get("legacyId").getAsString();
            Matcher matcher = LEGACY_ID.matcher(legacyId);
            if (!matcher.matches()) {
                continue;
            }
            String family = matcher.group(1).toLowerCase(Locale.ROOT);
            String form = switch (matcher.group(2)) {
                case "dustSmall" -> "small_dust";
                case "dustTiny" -> "tiny_dust";
                default -> matcher.group(2);
            };
            if (matcher.group(3) != null) {
                form += "_overlay";
            }
            assets.add(new Asset(
                row.get("sourceEntryKey").getAsString(),
                legacyId,
                row.get("sourcePath").getAsString(),
                row.get("resolution").getAsString(),
                "assets/gt6modern/textures/item/material/" + family + "/" + form + ".png"
            ));
        }
        assets.sort(Comparator.comparing(asset -> keyOrder(asset.sourceEntryKey())));
        return List.copyOf(assets);
    }

    private static String keyOrder(String sourceEntryKey) {
        return sourceEntryKey
            .replace("_overlay.png-", ".0-overlay.png-")
            .replace(".png-", ".1-base.png-");
    }

    private static Set<String> generatedItemModelTextures() throws IOException {
        Path directory = ROOT.resolve(
            "neoforge/src/generated/resources/assets/gt6modern/models/item"
        );
        Set<String> textures = new HashSet<>();
        try (Stream<Path> paths = Files.walk(directory)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .filter(file -> file.getFileName().toString().endsWith(".json")).toList()) {
                JsonObject model = JsonParser.parseString(
                    Files.readString(path, StandardCharsets.UTF_8)
                ).getAsJsonObject();
                JsonObject values = model.getAsJsonObject("textures");
                if (values == null) {
                    continue;
                }
                for (String layer : List.of("layer0", "layer1")) {
                    if (values.has(layer)) {
                        textures.add(values.get(layer).getAsString());
                    }
                }
            }
        }
        return Set.copyOf(textures);
    }

    private static Set<String> targets(List<Asset> assets) {
        Set<String> result = new HashSet<>();
        assets.forEach(asset -> assertTrue(result.add(asset.target()),
            "duplicate target: " + asset.target()));
        return Set.copyOf(result);
    }

    private static Set<String> expectedTargets() {
        Set<String> result = new HashSet<>();
        EXPECTED_SHA256_BY_RESOURCE_ID.keySet().forEach(resourceId ->
            assertTrue(result.add(resourceTarget(resourceId)), "duplicate target for " + resourceId)
        );
        return Set.copyOf(result);
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> result = new HashSet<>();
        for (JsonElement element : array) {
            result.add(element.getAsString());
        }
        return Set.copyOf(result);
    }

    private static String modernRelativePath(String target) {
        return "neoforge/src/main/resources/" + target;
    }

    private static String presentationResourceId(String resourceId) {
        return resourceId.replace("item/material/", "item/material_family/")
            .replace("/small_dust", "/dustsmall")
            .replace("/tiny_dust", "/dusttiny");
    }

    private static String resourceTarget(String resourceId) {
        return "assets/gt6modern/textures/"
            + resourceId.substring("gt6modern:".length()) + ".png";
    }

    private static String resourceId(String target) {
        String prefix = "assets/gt6modern/textures/";
        assertTrue(target.startsWith(prefix), "unexpected asset target root: " + target);
        assertTrue(target.endsWith(".png"), "unexpected asset target suffix: " + target);
        return "gt6modern:" + target.substring(prefix.length(), target.length() - 4);
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private static JsonObject load(String relativePath) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relativePath), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private record Asset(
        String sourceEntryKey,
        String legacyId,
        String sourcePath,
        String resolution,
        String target
    ) {
    }
}
