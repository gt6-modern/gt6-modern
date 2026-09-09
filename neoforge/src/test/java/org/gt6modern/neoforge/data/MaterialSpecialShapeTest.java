// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.neoforge.client.MaterialFormModelLoader;
import org.junit.jupiter.api.Test;

class MaterialSpecialShapeTest {
    // D141 semantic template contract: a stone-textured full cube is not a slab.
    @Test
    void externalSlabAndStairRetainTheirVisibleHalfBlockSilhouette() throws Exception {
        var slab = elements("slab");
        assertEquals(8, slab.get(0).getAsJsonObject().getAsJsonArray("to").get(1).getAsInt());
        var stair = elements("stair");
        assertEquals(2, stair.size());
        assertEquals(8, stair.get(0).getAsJsonObject().getAsJsonArray("to").get(1).getAsInt());
        assertEquals(8, stair.get(1).getAsJsonObject().getAsJsonArray("from").get(1).getAsInt());
    }

    @Test
    void glassPaneUsesNarrowThicknessInsteadOfOpaqueFullCubeGeometry() throws Exception {
        var pane = elements("paneGlass").get(0).getAsJsonObject();
        assertEquals(7, pane.getAsJsonArray("from").get(0).getAsInt());
        assertEquals(9, pane.getAsJsonArray("to").get(0).getAsInt());
    }

    private static JsonArray elements(String legacyId) throws Exception {
        var form = CompleteContentCatalog.loadDefault().forms().stream()
            .filter(entry -> entry.legacyId().equals(legacyId)).findFirst().orElseThrow();
        var factory = MaterialFormModelLoader.class.getDeclaredMethod("cube", FormCatalogEntry.class);
        factory.setAccessible(true);
        return ((JsonObject) factory.invoke(null, form)).getAsJsonArray("elements");
    }
}
