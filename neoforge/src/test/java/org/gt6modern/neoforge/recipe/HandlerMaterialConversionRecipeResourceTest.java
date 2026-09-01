// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class HandlerMaterialConversionRecipeResourceTest {
    @Test
    void datapackLoadsTheRegisteredSpecialRecipeSerializer() {
        var resource = getClass().getResourceAsStream(
            "/data/gt6modern/recipe/handler_material_conversion.json"
        );
        assertNotNull(resource);
        try (var reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
            var json = JsonParser.parseReader(reader).getAsJsonObject();
            assertEquals("gt6modern:handler_material_conversion", json.get("type").getAsString());
            assertEquals("misc", json.get("category").getAsString());
        } catch (java.io.IOException exception) {
            throw new AssertionError(exception);
        }
    }
}
