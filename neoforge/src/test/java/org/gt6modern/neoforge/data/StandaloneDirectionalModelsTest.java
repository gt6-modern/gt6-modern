// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Source variant assets remain complete even when their old gameplay is unowned. */
class StandaloneDirectionalModelsTest {
    @Test
    void southwestCurveRotatesTheSourceSoutheastCornerIntoTheCorrectWorldQuadrant() throws Exception {
        var rotation = block("rail_steel_source_7").getAsJsonObject("transform").getAsJsonArray("rotation");
        var quaternion = new org.joml.Quaternionf(rotation.get(0).getAsFloat(), rotation.get(1).getAsFloat(),
            rotation.get(2).getAsFloat(), rotation.get(3).getAsFloat());
        var actual = new org.joml.Vector3f(.25F, 0, .25F).rotate(quaternion);
        assertEquals(-.25F, actual.x, .00001, "Southwest curve must face west, not east");
        assertEquals(.25F, actual.z, .00001, "Southwest curve must face south, not north");
    }

    @Test
    void railsHaveRaisedAndCurvedSourceModelsNotJustTwoFlatTextures() throws Exception {
        var raised = block("rail_steel_source_4");
        assertEquals("minecraft:block/template_rail_raised_ne", raised.get("parent").getAsString());
        var curve = block("rail_steel_source_6");
        assertEquals("gt6modern:block/legacy/standalone/iconsets/rail_turned_steel",
            curve.getAsJsonObject("textures").get("rail").getAsString());
        var active = block("rail_booster_steel_source_12");
        assertEquals("gt6modern:block/legacy/standalone/iconsets/rail_booster_active_steel",
            active.getAsJsonObject("textures").get("rail").getAsString());
    }

    @Test
    void pathsRetainAllTwelveSourceSoilVariantsAndDirtUnderSideOverlay() throws Exception {
        var ordinary = block("paths_source_0");
        assertEquals("minecraft:block/dirt", ordinary.getAsJsonObject("textures").get("side").getAsString());
        assertEquals(2, ordinary.getAsJsonArray("elements").size(), "Dirt base plus four side overlays");
        var externalAbsent = block("paths_source_11");
        assertEquals("gt6modern:block/legacy/standalone/iconsets/path_top",
            externalAbsent.getAsJsonObject("textures").get("bottom").getAsString(),
            "Textures.DIRTS source default before optional external-mod icon substitution");
        assertEquals(7, block("paths_source_half_0").getAsJsonArray("elements")
            .get(0).getAsJsonObject().getAsJsonArray("to").get(1).getAsInt());
    }

    private static JsonObject block(String path) throws Exception {
        String resource = "/assets/gt6modern/models/block/" + path + ".json";
        try (var input = StandaloneDirectionalModelsTest.class.getResourceAsStream(resource)) {
            assertNotNull(input, "Missing actual source variant model: " + resource);
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
