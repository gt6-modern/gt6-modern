// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * D203: the two source bales (legacy BlockBaseBale + Textures.BlockIcons.BALES_CROP /
 * BALES_GRASS) used to emit a single-variant vanilla-stone cube_all placeholder even though
 * the exact iconset textures had already been imported. They are four-variety pillars now:
 * end/side per variety, axis x/y/z rotations, and the item shows the default variety.
 */
class BaleBlockAssetsTest {
    private static final String ICONSETS = "gt6modern:block/legacy/standalone/iconsets/";

    @Test
    void cropBaleHasFourVarietiesWithExactImportedRyeOatBarleyRiceIconsets() throws IOException {
        assertBale("bale_crop",
            new String[] {"rye_top", "oat_top", "barley_top", "rice_top"},
            new String[] {"rye_side", "oat_side", "barley_side", "rice_side"});
    }

    @Test
    void grassBaleHasFourVarietiesWithExactImportedFreshDryMoldyRottenIconsets() throws IOException {
        assertBale("bale_grass",
            new String[] {"grass_top", "grass_top_dry", "grass_top_moldy", "grass_top_rotten"},
            new String[] {"grass_side", "grass_side_dry", "grass_side_moldy", "grass_side_rotten"});
    }

    private static void assertBale(String path, String[] tops, String[] sides) throws IOException {
        for (int variety = 0; variety < 4; variety++) {
            // Both faces must be packaged evidence, not an unresolved reference.
            for (String texture : new String[] {tops[variety], sides[variety]}) {
                String resource = "assets/gt6modern/textures/block/legacy/standalone/iconsets/"
                    + texture + ".png";
                assertNotNull(BaleBlockAssetsTest.class.getClassLoader().getResource(resource),
                    "packaged iconset " + resource);
            }
        }

        JsonObject state = generatedJson("assets/gt6modern/blockstates/" + path + ".json");
        JsonObject variants = state.getAsJsonObject("variants");
        assertEquals(12, variants.size(), "axis x/y/z times four varieties of " + path);
        for (int variety = 0; variety < 4; variety++) {
            String stem = variety == 0 ? path : path + "_" + variety;
            JsonObject vertical = variants.getAsJsonObject("axis=y,variant=" + variety);
            assertNotNull(vertical, "axis=y,variant=" + variety);
            assertEquals("gt6modern:block/" + stem, vertical.get("model").getAsString());
            assertEquals(0, vertical.has("x") ? vertical.get("x").getAsInt() : 0);
            assertEquals(0, vertical.has("y") ? vertical.get("y").getAsInt() : 0);
            for (String axis : new String[] {"x", "z"}) {
                JsonObject horizontal = variants.getAsJsonObject("axis=" + axis + ",variant=" + variety);
                assertNotNull(horizontal, "axis=" + axis + ",variant=" + variety);
                assertEquals("gt6modern:block/" + stem + "_horizontal",
                    horizontal.get("model").getAsString());
                assertEquals(90, horizontal.get("x").getAsInt());
                assertEquals("x".equals(axis) ? 90 : 0,
                    horizontal.has("y") ? horizontal.get("y").getAsInt() : 0);
            }

            // Vertical model: real iconset side/end, no vanilla stone placeholder.
            String verticalPath = "assets/gt6modern/models/block/" + stem + ".json";
            String verticalRaw = generatedText(verticalPath);
            assertTrue(!verticalRaw.contains("minecraft:block/stone"),
                "no vanilla stone placeholder in " + verticalPath);
            JsonObject verticalModel = generatedJson(verticalPath);
            assertEquals("minecraft:block/cube_column", verticalModel.get("parent").getAsString());
            assertEquals(ICONSETS + sides[variety],
                verticalModel.getAsJsonObject("textures").get("side").getAsString());
            assertEquals(ICONSETS + tops[variety],
                verticalModel.getAsJsonObject("textures").get("end").getAsString());

            String horizontalPath = "assets/gt6modern/models/block/" + stem + "_horizontal.json";
            JsonObject horizontalModel = generatedJson(horizontalPath);
            assertEquals("minecraft:block/cube_column_horizontal",
                horizontalModel.get("parent").getAsString());
            assertEquals(ICONSETS + sides[variety],
                horizontalModel.getAsJsonObject("textures").get("side").getAsString());
            assertEquals(ICONSETS + tops[variety],
                horizontalModel.getAsJsonObject("textures").get("end").getAsString());
        }

        // The inventory form shows the default variety (variant 0, axis y).
        JsonObject item = generatedJson("assets/gt6modern/models/item/" + path + ".json");
        assertEquals("gt6modern:block/" + path, item.get("parent").getAsString());
    }

    private static String generatedText(String resource) throws IOException {
        try (var in = BaleBlockAssetsTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(in, "missing generated resource " + resource);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static JsonObject generatedJson(String resource) throws IOException {
        try (var in = BaleBlockAssetsTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(in, "missing generated resource " + resource);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                .getAsJsonObject();
        }
    }
}
