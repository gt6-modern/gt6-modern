// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockDrops;
import org.junit.jupiter.api.Test;

class StoneLayerVanillaIndicatorTest {
    @Test
    void missingModHostStillProducesAValidPhysicalStoneRockPayload() {
        var chert = OverworldStoneLayers.layers().get(10);
        var material = StoneLayerIndicatorRockPlacement.surfaceMaterial(chert, chert.material());
        assertTrue(StoneLayerIndicatorRockDrops.supports(material),
            "Vanilla physical stone must map to its canonical GT material, not minecraft:stone");
        assertEquals("gt6modern:stone", material.toString());
        assertFalse(StoneLayerIndicatorRockDrops.single(material).isEmpty());
    }
}
