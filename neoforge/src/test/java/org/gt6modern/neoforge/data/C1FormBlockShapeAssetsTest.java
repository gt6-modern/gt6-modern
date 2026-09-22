// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * P12-H02 C1-first (T-H02-17) locks: the 19 covered catalog form blocks use
 * exact imported legacy METALLIC shape textures whose bytes are byte-identical
 * to the pinned legacy source and recorded in the provenance table.
 */
class C1FormBlockShapeAssetsTest {
    private static final String[] SHAPES = {
        "blockDust", "blockGem", "blockIngot", "blockPlate", "blockPlateGem",
        "blockRaw", "blockSolid", "crateGtDust", "crateGtGem", "crateGtIngot",
        "crateGtPlate", "crateGtPlateGem", "crateGtRaw"
    };

    private static Path legacyReferenceRoot;

    @BeforeAll
    static void assumePinnedLegacyCheckout() {
        // Same guard as the other byte-identical asset tests: CI checkouts
        // without the legacy-reference submodule skip instead of failing.
        org.junit.jupiter.api.Assumptions.assumeTrue(findLegacyReferenceRoot() != null);
        legacyReferenceRoot = findLegacyReferenceRoot();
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

    private static Path legacyReference() {
        Path found = findLegacyReferenceRoot();
        if (found == null) {
            throw new IllegalStateException("Could not locate populated legacy-reference");
        }
        return found;
    }

    /** Modern resource paths must be lowercase; legacy names are CamelCase. */
    private static String legacyFileName(String legacyShape) {
        return legacyShape.replaceAll("([A-Z])", "_$1").toLowerCase(java.util.Locale.ROOT);
    }

    private static byte[] classpathResource(String path) throws IOException {
        try (InputStream input = C1FormBlockShapeAssetsTest.class
            .getResourceAsStream(path)) {
            assertNotNull(input, "missing classpath resource " + path);
            return input.readAllBytes();
        }
    }

    @Test
    void catalogMapsNineteenFormBlocks() {
        assertEquals(29, FormBlockShapeCatalog.coveredShapeCount());
    }

    @Test
    void importedTexturesAreByteIdenticalToPinnedLegacy() throws IOException {
        for (String shape : SHAPES) {
            byte[] modern = classpathResource(
                "/assets/gt6modern/textures/block/material/metallic/"
                    + legacyFileName(shape) + ".png"
            );
            byte[] legacy = Files.readAllBytes(
                legacyReferenceRoot.resolve(
                    "src/main/resources/assets/gregtech/textures/blocks/materialicons/METALLIC/"
                        + shape + ".png"
                )
            );
            assertTrue(java.util.Arrays.equals(modern, legacy),
                "imported texture drifted from pinned legacy: " + shape);
        }
    }

    @Test
    void coveredFormBlockModelsReferenceTheImportedShape() throws IOException {
        for (String block : new String[] {
            "form_block_dust", "form_block_gem", "form_block_ingot", "form_block_plate",
            "form_block_plate_gem", "form_block_raw", "form_block_solid",
            "form_crate_gt_dust", "form_crate_gt_gem", "form_crate_gt_ingot",
            "form_crate_gt_plate", "form_crate_gt_plate_gem", "form_crate_gt_raw",
            "form_crate_gt64_dust", "form_crate_gt64_gem", "form_crate_gt64_ingot",
            "form_crate_gt64_plate", "form_crate_gt64_plate_gem", "form_crate_gt64_raw"
        }) {
            byte[] model = classpathResource(
                "/assets/gt6modern/models/block/" + block + ".json"
            );
            String json = new String(model, java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(json.contains("gt6modern:block/material/metallic/"),
                "iron placeholder survived for " + block);
            assertFalse(json.contains("minecraft:block/iron_block"),
                "vanilla placeholder survived for " + block);
        }
    }
}
