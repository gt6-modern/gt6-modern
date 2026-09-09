// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.neoforge.client.MaterialFormModelLoader;
import org.junit.jupiter.api.Test;

class MaterialHostedOreGeometryTest {
    @Test
    void realOreGeometryIncludesAnUntintedHostBelowMaterialAndOverlay() throws Exception {
        var form = CompleteContentCatalog.loadDefault().form("ore_gravel").orElseThrow();
        var factory = MaterialFormModelLoader.class.getDeclaredMethod("cube", FormCatalogEntry.class);
        factory.setAccessible(true);
        var geometry = (JsonObject) factory.invoke(null, form);
        var elements = geometry.getAsJsonArray("elements");
        assertEquals(3, elements.size(), "Hosted ore needs host, material base, and untinted overlay");
        assertEquals("host", elements.get(0).getAsJsonObject().getAsJsonObject("faces")
            .getAsJsonObject("north").get("texture").getAsString());
        assertEquals("minecraft:block/gravel", MaterialFormVisuals.textures(form, "METALLIC", true)
            .get("host").toString());
    }
}
