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
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * D210: the ten plain metal rails {@code rail_<metal>} draw the legacy RAIL_STRAIGHT iconsets
 * that P12-H02 imported and PXL-locked under
 * {@code block/legacy/standalone/iconsets/rail_straight_<metal>.png}, instead of the
 * vanilla-stone {@code cube_all} placeholder. {@code rail_road} stays deferred (stripe /
 * reflector variant ambiguity) and is not part of this stage.
 */
class PlainRailAssetsTest {
    private static final List<String> METALS = List.of(
        "adamantium", "aluminium", "bronze", "magnalium", "stainlesssteel",
        "steel", "titanium", "tungsten", "tungstencarbide", "tungstensteel"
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
        InputStream input = PlainRailAssetsTest.class.getResourceAsStream(path);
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
    void tenPlainMetalRailsUseTheirImportedStraightIconsets() throws IOException {
        assertEquals(10, METALS.size());
        for (String metal : METALS) {
            String block = "rail_" + metal;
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
            assertEquals("minecraft:cutout", model.get("render_type").getAsString(),
                "the straight rail sprite has transparent gaps and must render cutout");
            String expected = "gt6modern:block/legacy/standalone/iconsets/rail_straight_" + metal;
            assertEquals(expected, model.getAsJsonObject("textures").get("all").getAsString(),
                "rail iconset of " + block);
            assertEquals("gt6modern:block/" + block,
                json("/assets/gt6modern/models/item/" + block + ".json")
                    .get("parent").getAsString(),
                "item model of " + block);
            String png = "/assets/gt6modern/textures/block/legacy/standalone/iconsets/rail_straight_"
                + metal + ".png";
            assertTrue(bytes(png).length > 0, "packaged iconset " + png);
        }
    }

    @Test
    void railRoadAndTheDeferredPlaceholderSetStayOutOfThisStage() throws IOException {
        assertEquals(METALS.size(), PlainRailAssets.METALS.size());
        for (String metal : METALS) {
            assertEquals(
                "gt6modern:block/legacy/standalone/iconsets/rail_straight_" + metal,
                PlainRailAssets.texture("rail_" + metal), "mapping for rail_" + metal);
        }
        assertNull(PlainRailAssets.texture("rail_road"),
            "rail_road stays deferred for the stripe/reflector variant ambiguity");
        assertNull(PlainRailAssets.texture("rail_booster_adamantium"));
        assertNull(PlainRailAssets.texture("rail_detector_steel"));
        assertNull(PlainRailAssets.texture("bars_adamantium"));
        assertNull(PlainRailAssets.texture(null));
        // rail_road keeps its placeholder and is not drawn from a guessed variant sprite.
        String road = new String(bytes("/assets/gt6modern/models/block/rail_road.json"),
            StandardCharsets.UTF_8);
        assertTrue(road.contains("minecraft:block/stone"),
            "rail_road must keep its documented deferred placeholder");
    }

    @Test
    void onlyTheTenPlainRailsAreRegisteredNonOccluding() {
        for (String metal : METALS) {
            String path = "rail_" + metal;
            assertTrue(PlainRailAssets.isPlainRail(path), "isPlainRail(" + path + ")");
            var block = org.gt6modern.neoforge.registration.Gt6Blocks.catalogStandaloneBlocks()
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", path));
            assertNotNull(block, path + " is registered");
            assertFalse(block.get().defaultBlockState().canOcclude(),
                path + " draws a cutout sprite with transparent gaps and must not cull neighbours");
        }
        assertFalse(PlainRailAssets.isPlainRail("rail_road"));
        for (String stillOccluding : new String[] {"rail_road", "bars_adamantium", "asphalt"}) {
            var block = org.gt6modern.neoforge.registration.Gt6Blocks.catalogStandaloneBlocks()
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", stillOccluding));
            assertNotNull(block, stillOccluding + " is registered");
            assertTrue(block.get().defaultBlockState().canOcclude(),
                stillOccluding + " keeps its existing occlusion behaviour");
        }
    }

    @Test
    void railIconsetsRemainByteIdenticalToPinnedLegacy() throws IOException {
        org.junit.jupiter.api.Assumptions.assumeTrue(legacyReferenceRoot != null,
            "legacy-reference checkout not present");
        assertEquals(PINNED_LEGACY_COMMIT, legacyHead(legacyReferenceRoot),
            "legacy-reference checkout must be at the pinned commit before comparing bytes");
        for (String metal : METALS) {
            byte[] modern = bytes("/assets/gt6modern/textures/block/legacy/standalone/iconsets/"
                + "rail_straight_" + metal + ".png");
            byte[] legacy = Files.readAllBytes(legacyReferenceRoot.resolve(
                "src/main/resources/assets/gregtech/textures/blocks/iconsets/RAIL_STRAIGHT_"
                    + metal.toUpperCase(Locale.ROOT) + ".png"));
            assertTrue(java.util.Arrays.equals(modern, legacy),
                "imported rail iconset drifted from pinned legacy: " + metal);
        }
    }
}
