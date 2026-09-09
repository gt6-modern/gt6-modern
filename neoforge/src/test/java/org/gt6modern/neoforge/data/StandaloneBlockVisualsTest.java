// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.junit.jupiter.api.Test;

class StandaloneBlockVisualsTest {
    @Test
    void everyStandaloneIdentityAndEverySourceVariantHasReviewedResources() {
        int count = 0;
        for (var entry : CompleteContentCatalog.loadDefault().standaloneBlocks()) {
            var definition = StandaloneBlockVisuals.require(entry.registryPath());
            for (var variant : definition.variants()) {
                for (var texture : List.of(variant.side(), variant.top(), variant.bottom())) {
                    if (texture.getNamespace().equals("minecraft")) continue;
                    assertNotNull(getClass().getResource("/assets/gt6modern/textures/" + texture.getPath() + ".png"),
                        entry.registryPath() + " -> " + texture);
                }
            }
            count++;
        }
        assertTrue(count >= 101, "The original standalone catalog must remain complete, including approved new identities");
    }

    @Test
    void sourceArraysKeepIdentityAndGeometryDifferences() {
        assertEquals(4, StandaloneBlockVisuals.require("beam_1").variants().size());
        assertEquals(16, StandaloneBlockVisuals.require("planks").variants().size());
        assertEquals(1, StandaloneBlockVisuals.require("planks2").variants().size());
        assertEquals(16, StandaloneBlockVisuals.require("spikes_steel").variants().size());
        assertEquals(15, StandaloneBlockVisuals.require("spikes_steel").variants().get(15).sourceMeta());
        assertEquals(StandaloneBlockVisuals.Shape.CROSS, StandaloneBlockVisuals.require("flower_a").shape());
        assertEquals(StandaloneBlockVisuals.Shape.RAIL, StandaloneBlockVisuals.require("rail_steel").shape());
        assertEquals("gt6modern:block/legacy/standalone/iconsets/rail_booster_active_steel",
            StandaloneBlockVisuals.require("rail_booster_steel").variants().stream()
                .filter(variant -> variant.sourceMeta() == 8).findFirst().orElseThrow().side().toString());
        assertEquals("gt6modern:block/legacy/standalone/iconsets/long_dist_wire_luv",
            StandaloneBlockVisuals.require("longdistwire_01").variants().get(3).side().toString());
    }
}
