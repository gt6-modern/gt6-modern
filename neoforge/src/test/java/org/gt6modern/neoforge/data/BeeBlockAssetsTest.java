// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * D184: the <em>player-facing</em> bee blocks — {@code gt6modern:bumbliary},
 * {@code gt6modern:bumbliary_advanced} and {@code gt6modern:bumble_hive} — must render the
 * pinned legacy art, not the vanilla beehive placeholder and not the project-original
 * placeholder textures.
 *
 * <p>This is the assertion the original batch was missing: the art had been wired to the
 * catalog shell rows ({@code machine/placeable/32741|32007|32755}) while the blocks a player
 * actually places kept the placeholder — the same "art on the non-functional copy" defect
 * Codex reported for the bumblelyzer batch.</p>
 */
class BeeBlockAssetsTest {

    /** Provider path -> {legacy art dir, side leaf} for the two Bumbliary variants. */
    private static final Map<String, String[]> BUMBLIARY = new LinkedHashMap<>();

    static {
        BUMBLIARY.put("bumbliary", new String[] {"tools/bumbliary", "sides"});
        BUMBLIARY.put("bumbliary_advanced", new String[] {"tools/bumbliary_adv", "sides"});
    }

    @Test
    void bumbliaryVariantsUseTheLegacyArtWithAnOverlayLayer() {
        for (var row : BUMBLIARY.entrySet()) {
            String path = row.getKey();
            String dir = row.getValue()[0];
            String side = row.getValue()[1];

            JsonObject model = BumbliaryAssetsProvider.blockModelJson(path);
            JsonObject textures = model.getAsJsonObject("textures");
            assertNotNull(textures, "no textures block for " + path);

            assertEquals("gt6modern:block/machine/" + dir + "/colored/top",
                textures.get("top").getAsString(), path + " top");
            assertEquals("gt6modern:block/machine/" + dir + "/colored/bottom",
                textures.get("bottom").getAsString(), path + " bottom");
            assertEquals("gt6modern:block/machine/" + dir + "/colored/" + side,
                textures.get("side").getAsString(), path + " side");
            assertEquals("gt6modern:block/machine/" + dir + "/overlay/top",
                textures.get("overlay_top").getAsString(), path + " overlay top");
            assertEquals("gt6modern:block/machine/" + dir + "/overlay/bottom",
                textures.get("overlay_bottom").getAsString(), path + " overlay bottom");
            assertEquals("gt6modern:block/machine/" + dir + "/overlay/" + side,
                textures.get("overlay_side").getAsString(), path + " overlay side");

            String serialized = model.toString();
            assertFalse(serialized.contains("beehive"),
                path + " must not reference the vanilla beehive placeholder");
            // coloured element plus a coincident overlay element
            assertEquals(2, model.getAsJsonArray("elements").size(),
                path + " needs a base and an overlay element");
            // The BlockItem delegates to this model, so the root must keep the standard
            // block display transforms; elements without a parent inherit none.
            assertEquals("minecraft:block/block", model.get("parent").getAsString(),
                path + " must inherit the standard block display transforms");
        }
    }

    @Test
    void bumbleHiveUsesTheLegacyArtWithAnOverlayLayer() {
        JsonObject model = BumbleHiveAssetsProvider.blockModelJson();
        JsonObject textures = model.getAsJsonObject("textures");
        assertEquals("gt6modern:block/machine/nature/bumblehive/colored/top",
            textures.get("top").getAsString());
        assertEquals("gt6modern:block/machine/nature/bumblehive/colored/bottom",
            textures.get("bottom").getAsString());
        // Singular leaf on purpose: legacy declares nature/bumblehive/colored/side.
        assertEquals("gt6modern:block/machine/nature/bumblehive/colored/side",
            textures.get("side").getAsString());
        assertEquals("gt6modern:block/machine/nature/bumblehive/overlay/side",
            textures.get("overlay_side").getAsString());
        assertFalse(model.toString().contains("block/bumble_hive/"),
            "the hive must no longer use the project-original bumble_hive textures");
        assertEquals("minecraft:block/block", model.get("parent").getAsString(),
            "the hive item must inherit the standard block display transforms");
        assertEquals(2, model.getAsJsonArray("elements").size());
    }

    /**
     * #457 gave the five Bumblelyzer tiers their own imported art, so this provider no
     * longer leaves them on the vanilla beehive placeholder. The assertion is inverted
     * rather than deleted: it now pins the new behaviour, so a later regression that
     * silently drops the bumblelyzer art fails here instead of passing unnoticed.
     */
    @Test
    void bumblelyzerTiersRenderTheirOwnImportedArtNotThePlaceholder() {
        JsonObject model = BumbliaryAssetsProvider.layeredBlockModelJson("basicmachines/bumblelyzer");
        String json = model.toString();
        assertTrue(json.contains("basicmachines/bumblelyzer"),
            "the five tiers must reference their own imported art directory");
        assertFalse(json.contains("minecraft:block/beehive"),
            "the bumblelyzer tiers must no longer fall back to the vanilla beehive placeholder");
        // Two coincident elements: the tintable colored base plus the static overlay.
        assertEquals(2, model.getAsJsonArray("elements").size(),
            "bumblelyzer is a colored+overlay layered model");
        // The base pass must carry tint 0 or all five voltage tiers render the same grey (D187).
        assertTrue(json.contains("\"tintindex\""),
            "the colored base pass must be tintable so the five tiers differ");
    }
    @Test
    void everyImportedBeeTextureResolvesOnTheClasspath() throws IOException {
        Path root = repoRoot();
        Map<String, String> required = new LinkedHashMap<>();
        for (String[] dirAndSide : new String[][] {
            {"tools/bumbliary", "sides"},
            {"tools/bumbliary_adv", "sides"},
            {"nature/bumblehive", "side"},
        }) {
            String dir = dirAndSide[0];
            String side = dirAndSide[1];
            for (String layer : new String[] {"colored", "overlay"}) {
                for (String leaf : new String[] {"top", "bottom", side}) {
                    String rel = "assets/gt6modern/textures/block/machine/" + dir + "/"
                        + layer + "/" + leaf + ".png";
                    required.put(rel, dir + "/" + layer + "/" + leaf);
                }
            }
        }
        assertEquals(18, required.size(), "18 imported PNGs");
        for (var entry : required.entrySet()) {
            Path p = root.resolve("neoforge/src/main/resources").resolve(entry.getKey());
            assertTrue(Files.isRegularFile(p), "missing imported texture " + entry.getValue());
            assertTrue(Files.size(p) > 0, "empty imported texture " + entry.getValue());
        }
    }

    @Test
    void everyBumblelyzerOverlayStateTextureResolvesOnTheClasspath() throws IOException {
        Path root = repoRoot().resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer");
        for (String layer : new String[] {"overlay", "overlay_running", "overlay_active"}) {
            for (String leaf : new String[] {"bottom", "top", "front", "back", "left", "right"}) {
                Path p = root.resolve(layer).resolve(leaf + ".png");
                assertTrue(Files.isRegularFile(p),
                    "missing Bumblelyzer overlay texture " + layer + "/" + leaf);
                assertTrue(Files.size(p) > 0,
                    "empty Bumblelyzer overlay texture " + layer + "/" + leaf);
            }
        }
        assertTrue(Files.isRegularFile(root.resolve("overlay_active/front.png.mcmeta")),
            "the active front overlay is the animated legacy sheet");
    }

    /** Same convention as {@code VisualFamiliesManifestTest}: walk up to {@code settings.gradle}. */
    private static Path repoRoot() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("settings.gradle"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("repository root not found above " + System.getProperty("user.dir"));
        }
        return dir;
    }
}
