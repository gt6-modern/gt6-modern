// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.google.gson.JsonObject;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.neoforge.client.MaterialFormModelLoader;
import org.junit.jupiter.api.Test;

class MaterialPlantGeometryTest {
    @Test
    void genericSaplingUsesCrossedPlanesNotSixFullBlockFaces() throws Exception {
        var form = CompleteContentCatalog.loadDefault().form("tree_sapling").orElseThrow();
        var factory = MaterialFormModelLoader.class.getDeclaredMethod("cube", FormCatalogEntry.class);
        factory.setAccessible(true);
        var elements = ((JsonObject) factory.invoke(null, form)).getAsJsonArray("elements");
        assertEquals(2, elements.size());
        for (var element : elements) {
            var plane = element.getAsJsonObject();
            assertEquals(plane.getAsJsonArray("from").get(2), plane.getAsJsonArray("to").get(2));
            assertEquals(2, plane.getAsJsonObject("faces").size());
        }
    }

    @Test
    void genericLogEndGrainDoesNotRepeatTheBarkTexture() {
        var form = CompleteContentCatalog.loadDefault().form("log").orElseThrow();
        assertEquals(net.minecraft.resources.ResourceLocation.withDefaultNamespace("block/oak_log_top"),
            MaterialFormVisuals.textures(form, "WOOD", true).get("end"));
    }
}
