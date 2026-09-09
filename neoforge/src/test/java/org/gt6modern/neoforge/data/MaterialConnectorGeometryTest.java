// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.google.gson.JsonObject;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.neoforge.client.MaterialFormModelLoader;
import org.junit.jupiter.api.Test;

class MaterialConnectorGeometryTest {
    @Test
    void tinyPipeAndSingleWireRetainTheirSourceDiameterRatherThanFullCubes() throws Exception {
        assertBounds("pipe_tiny", 6, 10);
        assertBounds("wire_gt01", 7, 9);
        var pipe = CompleteContentCatalog.loadDefault().form("pipe_tiny").orElseThrow();
        assertEquals("gt6modern:block/material_family/metallic/pipeside",
            MaterialFormVisuals.textures(pipe, "METALLIC", true).get("side").toString());
    }

    private static void assertBounds(String path, int minimum, int maximum) throws Exception {
        var form = CompleteContentCatalog.loadDefault().form(path).orElseThrow();
        var factory = MaterialFormModelLoader.class.getDeclaredMethod("cube", FormCatalogEntry.class);
        factory.setAccessible(true);
        var geometry = (JsonObject) factory.invoke(null, form);
        var element = geometry.getAsJsonArray("elements").get(0).getAsJsonObject();
        assertEquals(minimum, element.getAsJsonArray("from").get(0).getAsInt(), path);
        assertEquals(maximum, element.getAsJsonArray("to").get(0).getAsInt(), path);
    }
}
