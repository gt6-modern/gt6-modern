// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * P12-H02 C1-second world-block locks: the 27 covered standalone blocks use
 * exact byte-identical copies of the pinned legacy iconsets textures, and no
 * covered block keeps a vanilla placeholder.
 */
class WorldBlockTextureCatalogTest {
    private static Path legacyReferenceRoot;

    @BeforeAll
    static void assumePinnedLegacyCheckout() {
        legacyReferenceRoot = findLegacyReferenceRoot();
        org.junit.jupiter.api.Assumptions.assumeTrue(legacyReferenceRoot != null);
    }

    private static Path findLegacyReferenceRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("legacy-reference/src"))) {
                return current.resolve("legacy-reference");
            }
            current = current.getParent();
        }
        return null;
    }

    private static byte[] classpathResource(String path) throws IOException {
        try (InputStream input = WorldBlockTextureCatalogTest.class.getResourceAsStream(path)) {
            assertNotNull(input, "missing classpath resource " + path);
            return input.readAllBytes();
        }
    }

    @Test
    void catalogCoversTwentySevenWorldBlocks() {
        assertEquals(27, WorldBlockTextureCatalog.coveredCount());
    }

    @Test
    void importedTexturesAreByteIdenticalToPinnedLegacy() throws IOException {
        assertLegacyTexture(
            "asphalt",
            "/assets/gt6modern/textures/block/legacy/standalone/iconsets/asphalt.png"
        );
        assertLegacyTexture(
            "concrete",
            "/assets/gt6modern/textures/block/legacy/standalone/iconsets/concrete.png"
        );
        assertLegacyTexture(
            "concrete_reinforced",
            "/assets/gt6modern/textures/block/legacy/standalone/iconsets/concrete_reinforced.png"
        );
        for (String block : new String[] {
            "cfoam_fresh", "concrete", "concrete_reinforced",
            "sand_magnetite", "sand_basaltic_mineral", "sand_granitic_mineral",
            "rail_booster_steel", "rail_detector_tungstensteel"
        }) {
            assertLegacyTexture(block, "/assets/gt6modern/textures/block/world/" + block + ".png");
        }
    }

    @Test
    void coveredBlockModelsUseTheImportedTexture() throws IOException {
        for (String block : new String[] {"asphalt", "concrete", "concrete_reinforced"}) {
            JsonObject blockstate = JsonParser.parseString(new String(classpathResource(
                "/assets/gt6modern/blockstates/" + block + ".json"
            ), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject variants = blockstate.getAsJsonObject("variants");
            assertNotNull(variants, "missing variants for " + block);
            assertEquals(16, variants.size(),
                "expected 16 color variants for " + block);
            for (int variant = 0; variant < 16; variant++) {
                String key = "color=" + variant;
                assertTrue(variants.has(key), "missing variant " + key + " for " + block);
                assertEquals(
                    "gt6modern:block/" + block + "_variant_" + variant,
                    variants.getAsJsonObject(key).get("model").getAsString(),
                    "unexpected model for " + key + " of " + block
                );
                JsonObject model = JsonParser.parseString(new String(classpathResource(
                    "/assets/gt6modern/models/block/" + block + "_variant_" + variant + ".json"
                ), StandardCharsets.UTF_8)).getAsJsonObject();
                assertEquals(
                    "gt6modern:block/legacy/standalone/iconsets/" + block,
                    model.getAsJsonObject("textures").get("all").getAsString(),
                    "unexpected all-texture for " + block + "_variant_" + variant
                );
                assertFalse(
                    new String(classpathResource(
                        "/assets/gt6modern/models/block/" + block + "_variant_" + variant + ".json"
                    ), StandardCharsets.UTF_8).contains("minecraft:block/stone"),
                    "vanilla placeholder survived for " + block + "_variant_" + variant
                );
            }
        }

        for (String block : new String[] {
            "cfoam_fresh",
            "sand_magnetite", "sand_basaltic_mineral", "sand_granitic_mineral",
            "rail_booster_adamantium", "rail_booster_tungstencarbide",
            "rail_detector_bronze", "rail_detector_tungstensteel"
        }) {
            byte[] model = classpathResource(
                "/assets/gt6modern/models/block/" + block + ".json"
            );
            String json = new String(model, StandardCharsets.UTF_8);
            assertTrue(json.contains("gt6modern:block/world/" + block),
                "imported texture lost for " + block);
            assertFalse(json.contains("minecraft:block/stone"),
                "vanilla placeholder survived for " + block);
        }
    }

    private static void assertLegacyTexture(String block, String modernPath) throws IOException {
        String legacyName = WorldBlockTextureCatalog.legacySource(block);
        byte[] modern = classpathResource(modernPath);
        byte[] legacy = Files.readAllBytes(legacyReferenceRoot.resolve(
            "src/main/resources/assets/gregtech/textures/blocks/iconsets/" + legacyName + ".png"
        ));
        assertTrue(java.util.Arrays.equals(modern, legacy),
            "imported texture drifted from pinned legacy: " + block);
    }
}
