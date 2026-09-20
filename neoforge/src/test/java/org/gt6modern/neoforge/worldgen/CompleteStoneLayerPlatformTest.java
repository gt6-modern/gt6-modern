// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertSame;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.junit.jupiter.api.Test;

class CompleteStoneLayerPlatformTest {
    @Test
    void absentOptionalChertHostResolvesTheRealVanillaStonePair() {
        var layer = new org.gt6modern.core.worldgen.StoneLayerDefinition(
            "chert_clean_install",
            org.gt6modern.core.material.MaterialId.gt6Modern("chert"),
            org.gt6modern.core.registry.NamespacedId.parse("minecraft:stone"),
            org.gt6modern.core.registry.NamespacedId.parse("minecraft:deepslate"));
        assertSame(Blocks.STONE,
            Gt6StoneLayerFeature.resolveLayerTargetBlock(layer, false, layer.material()));
        assertSame(Blocks.DEEPSLATE,
            Gt6StoneLayerFeature.resolveLayerTargetBlock(layer, true, layer.material()));
    }
}
