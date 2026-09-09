// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * P12-H02 C1-second (T-H02-20) locks: every form_ore_&lt;host&gt; catalog form
 * block uses the host-aware ore presentation (vanilla stone-family host +
 * untinted GT6 ore mask per D136), with no iron placeholder remaining.
 */
class FormOreHostModelsTest {
    private static final Set<String> ALLOWED_HOST_TEXTURES = Set.of(
        "minecraft:block/andesite", "minecraft:block/basalt", "minecraft:block/bedrock",
        "minecraft:block/blackstone", "minecraft:block/deepslate", "minecraft:block/diorite",
        "minecraft:block/end_stone", "minecraft:block/granite", "minecraft:block/gravel",
        "minecraft:block/mud", "minecraft:block/netherrack", "minecraft:block/red_sand",
        "minecraft:block/sand", "minecraft:block/sandstone", "minecraft:block/stone",
        "minecraft:block/dark_prismarine", "minecraft:block/prismarine"
    );

    private static byte[] classpathResource(String path) throws IOException {
        try (InputStream input = FormOreHostModelsTest.class.getResourceAsStream(path)) {
            assertNotNull(input, "missing classpath resource " + path);
            return input.readAllBytes();
        }
    }

    private static void assertNotNull(Object value, String message) {
        org.junit.jupiter.api.Assertions.assertNotNull(value, message);
    }

    private static List<String> generatedFormOreBlockModels() {
        List<String> ids = FormOreHostModelProvider.ownedFormOreBlocks();
        assertFalse(ids.isEmpty(), "catalog lost its form_ore blocks");
        return ids;
    }

    @Test
    void blockModelsUseHostAwareOrePresentationWithoutIronPlaceholder() throws IOException {
        for (String id : generatedFormOreBlockModels()) {
            String json = new String(classpathResource(
                "/assets/gt6modern/models/block/" + id + ".json"
            ), StandardCharsets.UTF_8);
            assertTrue(json.contains(FormOreHostCatalog.ORE_MASK_TEXTURE),
                "ore mask lost for " + id);
            assertTrue(json.contains("\"host\""), "host element lost for " + id);
            assertFalse(json.contains("minecraft:block/iron_block"),
                "iron placeholder survived for " + id);
        }
    }

    @Test
    void hostTexturesStayWithinTheAllowedVanillaStoneFamily() throws IOException {
        for (String id : generatedFormOreBlockModels()) {
            String json = new String(classpathResource(
                "/assets/gt6modern/models/block/" + id + ".json"
            ), StandardCharsets.UTF_8);
            boolean allowed = ALLOWED_HOST_TEXTURES.stream()
                .filter(json::contains)
                .count() >= 1;
            assertTrue(allowed, "unexpected host texture for " + id);
        }
    }

    @Test
    void itemModelsParentToTheirBlockModel() throws IOException {
        List<String> ids = generatedFormOreBlockModels();
        for (String id : ids) {
            String json = new String(classpathResource(
                "/assets/gt6modern/models/item/" + id + ".json"
            ), StandardCharsets.UTF_8);
            assertTrue(json.contains("gt6modern:block/" + id),
                "item model parent lost for " + id);
        }
    }

    @Test
    void coverageIsMaterial() {
        assertTrue(generatedFormOreBlockModels().size() >= 70,
            "form_ore coverage unexpectedly small");
    }
}
