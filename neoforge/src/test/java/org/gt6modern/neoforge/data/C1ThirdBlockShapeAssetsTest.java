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
 * P12-H02 C1-third (T-H02-27) locks: the generic stone-family form blocks use
 * exact byte-identical copies of the pinned legacy andesite template family,
 * and the material-less generic form blocks use the project-original
 * generic_block shape (D136 untinted route), with no iron placeholder left in
 * either subset.
 */
class C1ThirdBlockShapeAssetsTest {
    private static final String[] STONE_SHAPES = {
        "stone", "bricks", "bricks_chiseled", "cobble", "bricks_cracked",
        "cobble_mossy", "bricks_mossy", "smooth", "square_bricks"
    };

    private static final String[] STONE_FORM_BLOCKS = {
        "form_stone", "form_stone_bricks", "form_stone_chiseled", "form_stone_cobble",
        "form_stone_cracked", "form_stone_mossy", "form_stone_mossy_bricks",
        "form_stone_polished", "form_stone_smooth", "form_cobblestone"
    };

    private static final String[] GENERIC_BLOCKS = {
        "form_block", "form_block_bamboo", "form_block_glass",
        "form_block_secondary", "form_block_wool"
    };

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

    private static Path moduleDir() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("src/main/resources/assets/gt6modern"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate neoforge module dir");
    }

    private static byte[] classpathResource(String path) throws IOException {
        try (InputStream input = C1ThirdBlockShapeAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(input, "missing classpath resource " + path);
            return input.readAllBytes();
        }
    }

    @Test
    void stoneShapeTexturesAreByteIdenticalToPinnedAndesiteFamily() throws IOException {
        Path andesite = legacyReferenceRoot.resolve(
            "src/main/resources/assets/gregtech/textures/blocks/stones/gt.stone.andesite"
        );
        Path modern = moduleDir().resolve(
            "src/main/resources/assets/gt6modern/textures/block/material/metallic"
        );
        for (String legacy : new String[] {
            "STONE", "BRICKS", "BRICKS_CHISELED", "COBBLE", "BRICKS_CRACKED",
            "COBBLE_MOSSY", "BRICKS_MOSSY", "SMOOTH", "SQUARE_BRICKS"
        }) {
            String modernName = legacy.toLowerCase(java.util.Locale.ROOT);
            assertTrue(Files.exists(modern.resolve(modernName + ".png")),
                "missing imported stone shape " + modernName);
            assertTrue(java.util.Arrays.equals(
                    Files.readAllBytes(modern.resolve(modernName + ".png")),
                    Files.readAllBytes(andesite.resolve(legacy + ".png"))
                ), "byte drift for stone shape " + legacy);
        }
    }

    @Test
    void stoneFormBlocksUseImportedShapesWithoutIronPlaceholder() throws IOException {
        for (String block : STONE_FORM_BLOCKS) {
            String json = new String(classpathResource(
                "/assets/gt6modern/models/block/" + block + ".json"
            ), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(json.contains("gt6modern:block/material/metallic/"),
                "imported shape lost for " + block);
            assertFalse(json.contains("minecraft:block/iron_block"),
                "iron placeholder survived for " + block);
        }
    }

    @Test
    void genericFormBlocksUseTheOriginalGenericBlockShape() throws IOException {
        for (String block : GENERIC_BLOCKS) {
            String json = new String(classpathResource(
                "/assets/gt6modern/models/block/" + block + ".json"
            ), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(json.contains("item/form_shape/generic_block"),
                "generic_block shape lost for " + block);
            assertFalse(json.contains("minecraft:block/iron_block"),
                "iron placeholder survived for " + block);
        }
        byte[] texture = classpathResource(
            "/assets/gt6modern/textures/item/form_shape/generic_block.png"
        );
        assertTrue(java.util.Arrays.equals(
                texture, FormIconAssetsProvider.FormIconShapeArt.draw("generic_block")
            ), "generic_block texture drifted from the deterministic drawer");
    }

}
