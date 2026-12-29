// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * D212: the two decoration blocks that are legacy {@code BlockDiggable} carriers draw the
 * already-imported DIGGABLES iconsets that PXL/E04 packaged under
 * {@code block/legacy/standalone/iconsets/}: {@code peat} = {@code TURF} (meta 2),
 * {@code red_clay} = {@code CLAY_RED} (meta 3), instead of the vanilla-stone placeholder.
 * Other decor placeholders (e.g. {@code prismarine_dark}) are outside this stage.
 */
class DecorDiggableAssetsTest {
    private static final String PINNED_LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static Path legacyReferenceRoot;

    private static String legacyHead(Path legacyRoot) throws IOException {
        Path dotGit = legacyRoot.resolve(".git");
        Path gitDir;
        if (Files.isDirectory(dotGit)) {
            gitDir = dotGit;
        } else {
            String first = Files.readString(dotGit, StandardCharsets.UTF_8).lines()
                .findFirst().orElse("");
            if (!first.startsWith("gitdir:")) return null;
            gitDir = legacyRoot.resolve(first.substring("gitdir:".length()).trim()).normalize();
        }
        Path headFile = gitDir.resolve("HEAD");
        if (!Files.isRegularFile(headFile)) return null;
        String head = Files.readString(headFile, StandardCharsets.UTF_8).trim();
        if (!head.startsWith("ref:")) return head;
        String ref = head.substring("ref:".length()).trim();
        Path refFile = gitDir.resolve(ref);
        if (Files.isRegularFile(refFile)) {
            return Files.readString(refFile, StandardCharsets.UTF_8).trim();
        }
        Path packed = gitDir.resolve("packed-refs");
        if (Files.isRegularFile(packed)) {
            for (String line : Files.readAllLines(packed, StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#") || line.startsWith("^")) continue;
                String[] parts = line.split(" ", 2);
                if (parts.length == 2 && parts[1].trim().equals(ref)) return parts[0].trim();
            }
        }
        return null;
    }

    @BeforeAll
    static void findPinnedLegacyCheckout() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("legacy-reference/src"))) {
                legacyReferenceRoot = current.resolve("legacy-reference");
                return;
            }
            current = current.getParent();
        }
        legacyReferenceRoot = null;
    }

    private static InputStream resource(String path) {
        InputStream input = DecorDiggableAssetsTest.class.getResourceAsStream(path);
        assertNotNull(input, "missing classpath resource " + path);
        return input;
    }

    private static JsonObject json(String path) throws IOException {
        try (InputStream input = resource(path)) {
            return JsonParser.parseString(
                new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static byte[] bytes(String path) throws IOException {
        try (InputStream input = resource(path)) {
            return input.readAllBytes();
        }
    }

    @Test
    void turfAndRedClayUseTheirImportedDiggableIconsets() throws IOException {
        String[][] expected = {
            {"peat", "turf"},
            {"red_clay", "clay_red"}
        };
        for (String[] pair : expected) {
            String block = pair[0];
            String iconset = pair[1];
            JsonObject blockstate = json("/assets/gt6modern/blockstates/" + block + ".json");
            JsonObject variants = blockstate.getAsJsonObject("variants");
            assertEquals(1, variants.size(), "single cube variant of " + block);
            assertEquals("gt6modern:block/" + block,
                variants.getAsJsonObject("").get("model").getAsString());

            String modelPath = "/assets/gt6modern/models/block/" + block + ".json";
            String raw = new String(bytes(modelPath), StandardCharsets.UTF_8);
            assertFalse(raw.contains("minecraft:block/stone"),
                "vanilla stone placeholder in " + modelPath);
            JsonObject model = json(modelPath);
            assertEquals("minecraft:block/cube_all", model.get("parent").getAsString());
            assertEquals("gt6modern:block/legacy/standalone/iconsets/" + iconset,
                model.getAsJsonObject("textures").get("all").getAsString(),
                "diggable iconset of " + block);
            assertEquals("gt6modern:block/" + block,
                json("/assets/gt6modern/models/item/" + block + ".json")
                    .get("parent").getAsString(),
                "item model of " + block);
            assertTrue(bytes("/assets/gt6modern/textures/block/legacy/standalone/iconsets/"
                + iconset + ".png").length > 0, "packaged iconset for " + block);
        }
    }

    @Test
    void theMappingIsLimitedToTheTwoDiggableDecorCarriers() throws IOException {
        assertEquals("gt6modern:block/legacy/standalone/iconsets/turf", DecorDiggableAssets.texture("peat"));
        assertEquals("gt6modern:block/legacy/standalone/iconsets/clay_red", DecorDiggableAssets.texture("red_clay"));
        assertNull(DecorDiggableAssets.texture("prismarine_dark"),
            "prismarine has no imported iconset and keeps its placeholder");
        assertNull(DecorDiggableAssets.texture("prismarine_light"));
        assertNull(DecorDiggableAssets.texture("diggable"), "the diggable catalog block itself is untouched");
        assertNull(DecorDiggableAssets.texture("rail_road"));
        assertNull(DecorDiggableAssets.texture(null));
        // The other diggable carrier keeps its documented placeholder.
        String prismarine = new String(bytes("/assets/gt6modern/models/block/prismarine_dark.json"),
            StandardCharsets.UTF_8);
        assertTrue(prismarine.contains("minecraft:block/stone"),
            "prismarine_dark must keep its placeholder until its art is decided");
    }

    @Test
    void diggableIconsetsRemainByteIdenticalToPinnedLegacy() throws IOException {
        org.junit.jupiter.api.Assumptions.assumeTrue(legacyReferenceRoot != null,
            "legacy-reference checkout not present");
        assertEquals(PINNED_LEGACY_COMMIT, legacyHead(legacyReferenceRoot),
            "legacy-reference checkout must be at the pinned commit before comparing bytes");
        for (String[] pair : new String[][] {{"turf", "TURF"}, {"clay_red", "CLAY_RED"}}) {
            byte[] modern = bytes("/assets/gt6modern/textures/block/legacy/standalone/iconsets/"
                + pair[0] + ".png");
            byte[] legacy = Files.readAllBytes(legacyReferenceRoot.resolve(
                "src/main/resources/assets/gregtech/textures/blocks/iconsets/"
                    + pair[1] + ".png"));
            assertTrue(java.util.Arrays.equals(modern, legacy),
                "imported diggable iconset drifted from pinned legacy: " + pair[0]);
        }
    }
}
