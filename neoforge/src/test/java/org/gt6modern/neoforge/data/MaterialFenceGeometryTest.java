// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonObject;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.neoforge.client.MaterialFormModelLoader;
import org.junit.jupiter.api.Test;

class MaterialFenceGeometryTest {
    @Test
    void externalFenceItemUsesPostAndRailsRatherThanFlatPlankIcon() throws Exception {
        var form = CompleteContentCatalog.loadDefault().form("fence").orElseThrow();
        assertTrue(MaterialFormVisuals.volume(form, false), "The actual item loader must choose the 3D route");
        var factory = MaterialFormModelLoader.class.getDeclaredMethod("cube", FormCatalogEntry.class);
        factory.setAccessible(true);
        var elements = ((JsonObject) factory.invoke(null, form)).getAsJsonArray("elements");
        assertEquals(3, elements.size());
        assertEquals(6, elements.get(0).getAsJsonObject().getAsJsonArray("from").get(0).getAsInt());
        assertEquals(10, elements.get(0).getAsJsonObject().getAsJsonArray("to").get(0).getAsInt());
    }
}
