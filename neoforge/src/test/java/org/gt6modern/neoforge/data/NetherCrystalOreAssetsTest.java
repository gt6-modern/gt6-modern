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
import java.util.List;
import org.gt6modern.core.worldgen.NetherCrystalCatalog;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * D204: the twelve Nether crystal ore blocks draw the legacy CrystalOres iconsets
 * (BlockCrystalOres, Textures.BlockIcons.CRYSTAL_ORES) that P12-H02 imported and
 * PXL-locked under block/legacy/standalone/iconsets/crystal_ore_*.png, instead of
 * D107's temporary amethyst_block presentation.
 */
class NetherCrystalOreAssetsTest {
    private static final List<String> LEGACY_ORDER = List.of(
        "arsenopyrite", "chalcopyrite", "cinnabar", "cobaltite", "galena", "kesterite",
        "molybdenite", "pyrite", "sphalerite", "stannite", "stibnite", "tetrahedrite"
    );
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
    static void assumePinnedLegacyCheckout() {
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
        InputStream input = NetherCrystalOreAssetsTest.class.getResourceAsStream(path);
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
    void allTwelveCrystalBlocksUseTheirImportedLegacyIconsets() throws IOException {
        assertEquals(LEGACY_ORDER, NetherCrystalCatalog.MATERIAL_IDS,
            "legacy CrystalOres metadata order");
        assertEquals(12, NetherCrystalCatalog.MATERIAL_IDS.size());
        for (String material : LEGACY_ORDER) {
            String block = "nether_crystal_" + material;
            JsonObject blockstate = json("/assets/gt6modern/blockstates/" + block + ".json");
            JsonObject variants = blockstate.getAsJsonObject("variants");
            assertEquals(1, variants.size(), "single cube variant of " + block);
            assertEquals("gt6modern:block/" + block,
                variants.getAsJsonObject("").get("model").getAsString());

            String modelPath = "/assets/gt6modern/models/block/" + block + ".json";
            String raw = new String(bytes(modelPath), StandardCharsets.UTF_8);
            assertFalse(raw.contains("minecraft:block/amethyst_block"),
                "D107 amethyst placeholder survived in " + modelPath);
            assertFalse(raw.contains("minecraft:block/stone"),
                "vanilla stone placeholder in " + modelPath);
            JsonObject model = json(modelPath);
            assertEquals("minecraft:block/cube_all", model.get("parent").getAsString());
            String expected = "gt6modern:block/legacy/standalone/iconsets/crystal_ore_" + material;
            assertEquals(expected, model.getAsJsonObject("textures").get("all").getAsString(),
                "crystal ore iconset of " + block);
            assertEquals("gt6modern:block/" + block,
                json("/assets/gt6modern/models/item/" + block + ".json")
                    .get("parent").getAsString(),
                "item model of " + block);
            // The referenced texture is packaged.
            String png = "/assets/gt6modern/textures/block/legacy/standalone/iconsets/crystal_ore_"
                + material + ".png";
            assertTrue(bytes(png).length > 0, "packaged iconset " + png);
        }
    }

    @Test
    void crystalIconsetsRemainByteIdenticalToPinnedLegacy() throws IOException {
        org.junit.jupiter.api.Assumptions.assumeTrue(legacyReferenceRoot != null,
            "legacy-reference checkout not present");
        assertEquals(PINNED_LEGACY_COMMIT, legacyHead(legacyReferenceRoot),
            "legacy-reference checkout must be at the pinned commit before comparing bytes");
        for (String material : LEGACY_ORDER) {
            byte[] modern = bytes("/assets/gt6modern/textures/block/legacy/standalone/iconsets/crystal_ore_"
                + material + ".png");
            byte[] legacy = Files.readAllBytes(legacyReferenceRoot.resolve(
                "src/main/resources/assets/gregtech/textures/blocks/iconsets/CRYSTAL_ORE_"
                    + material.toUpperCase(java.util.Locale.ROOT) + ".png"));
            assertTrue(java.util.Arrays.equals(modern, legacy),
                "imported crystal ore iconset drifted from pinned legacy: " + material);
        }
    }
}
