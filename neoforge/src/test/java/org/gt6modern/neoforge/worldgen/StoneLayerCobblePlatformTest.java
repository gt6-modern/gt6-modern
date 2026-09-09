// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.StoneLayerFallbackTargets;
import org.gt6modern.core.worldgen.StoneLayerWindow;
import org.junit.jupiter.api.Test;

class StoneLayerCobblePlatformTest {
    @Test
    void chalkAndAbsentModLayersResolveTheirRegisteredMossyCarriers() {
        var chalk = StoneLayerWindow.rolling(OverworldStoneLayers.layers().get(50), 40);
        var chert = StoneLayerWindow.rolling(OverworldStoneLayers.layers().get(10), 40);
        var chalkBlock = Gt6StoneLayerFeature.resolveLayerFallbackBlock(chalk, false,
            StoneLayerFallbackTargets.Kind.MOSSY);
        assertEquals("gt6modern:mossy_marble", BuiltInRegistries.BLOCK.getKey(chalkBlock).toString());
        assertEquals("gt6modern:mossy_marble", BuiltInRegistries.ITEM.getKey(chalkBlock.asItem()).toString());
        var chertBlock = Gt6StoneLayerFeature.resolveLayerFallbackBlock(chert, false,
            StoneLayerFallbackTargets.Kind.MOSSY);
        assertEquals("minecraft:mossy_cobblestone", BuiltInRegistries.BLOCK.getKey(chertBlock).toString());
    }
}
