// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.gt6modern.core.worldgen.SurfaceRockPayload;
import org.junit.jupiter.api.Test;

class SurfaceRockAssetsProviderTest {
    @Test
    void blockstatePersistsEveryReviewedPayloadVariant() {
        var variants = SurfaceRockAssetsProvider.blockstateJson()
            .getAsJsonObject("variants");

        assertEquals(SurfaceRockPayload.values().length, variants.size());
        for (SurfaceRockPayload payload : SurfaceRockPayload.values()) {
            String name = payload.serializedName();
            assertEquals(
                "gt6modern:block/surface_rock_" + name,
                variants.getAsJsonObject("variant=" + name).get("model").getAsString()
            );
        }
    }

    @Test
    void lowProfileModelDoesNotPretendToBeAFullCube() {
        var model = SurfaceRockAssetsProvider.modelJson("minecraft:block/stone");
        var element = model.getAsJsonArray("elements").get(0).getAsJsonObject();

        assertEquals("minecraft:block/block", model.get("parent").getAsString());
        assertFalse(model.get("ambientocclusion").getAsBoolean());
        assertEquals(4, element.getAsJsonArray("from").get(0).getAsInt());
        assertEquals(0, element.getAsJsonArray("from").get(1).getAsInt());
        assertEquals(12, element.getAsJsonArray("to").get(0).getAsInt());
        assertEquals(4, element.getAsJsonArray("to").get(1).getAsInt());
        assertEquals(6, element.getAsJsonObject("faces").size());
    }

    @Test
    void stoneLayerIndicatorReusesTheGenericStoneRockModel() {
        assertEquals(
            "gt6modern:block/surface_rock_stone_rock",
            SurfaceRockAssetsProvider.stoneLayerIndicatorBlockstateJson()
                .getAsJsonObject("variants")
                .getAsJsonObject("")
                .get("model")
                .getAsString()
        );
    }
}
