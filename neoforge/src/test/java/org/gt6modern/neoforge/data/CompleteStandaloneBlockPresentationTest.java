// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class CompleteStandaloneBlockPresentationTest {
    @Test
    void standaloneAsphaltAndGlassRetainTheirActualSourceTextures() throws Exception {
        assertEquals("gt6modern:block/legacy/standalone/iconsets/asphalt",
            block("asphalt").getAsJsonObject("textures").get("all").getAsString());
        assertEquals("gt6modern:block/legacy/standalone/iconsets/glass_clear",
            block("glass").getAsJsonObject("textures").get("all").getAsString());
    }

    private static JsonObject block(String path) throws Exception {
        String resource = "/assets/gt6modern/models/block/" + path + ".json";
        try (var input = CompleteStandaloneBlockPresentationTest.class.getResourceAsStream(resource)) {
            assertNotNull(input, resource);
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
