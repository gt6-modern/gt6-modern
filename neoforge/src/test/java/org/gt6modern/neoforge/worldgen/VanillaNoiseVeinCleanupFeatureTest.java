// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;

class VanillaNoiseVeinCleanupFeatureTest {
    @Test
    void restoresExactVanillaNoiseVeinStatesInsideTheirNativeRanges() {
        assertEquals(
            Blocks.GRANITE.defaultBlockState(),
            VanillaNoiseVeinCleanupFeature.replacementForNoiseVein(
                Blocks.COPPER_ORE.defaultBlockState(),
                0
            )
        );
        assertEquals(
            Blocks.GRANITE.defaultBlockState(),
            VanillaNoiseVeinCleanupFeature.replacementForNoiseVein(
                Blocks.RAW_COPPER_BLOCK.defaultBlockState(),
                50
            )
        );
        assertEquals(
            Blocks.TUFF.defaultBlockState(),
            VanillaNoiseVeinCleanupFeature.replacementForNoiseVein(
                Blocks.DEEPSLATE_IRON_ORE.defaultBlockState(),
                -60
            )
        );
        assertEquals(
            Blocks.TUFF.defaultBlockState(),
            VanillaNoiseVeinCleanupFeature.replacementForNoiseVein(
                Blocks.RAW_IRON_BLOCK.defaultBlockState(),
                -8
            )
        );
    }

    @Test
    void leavesUnrelatedOrOutOfRangeBlocksUntouched() {
        assertNull(VanillaNoiseVeinCleanupFeature.replacementForNoiseVein(
            Blocks.COPPER_ORE.defaultBlockState(),
            -1
        ));
        assertNull(VanillaNoiseVeinCleanupFeature.replacementForNoiseVein(
            Blocks.DEEPSLATE_IRON_ORE.defaultBlockState(),
            -7
        ));
        assertNull(VanillaNoiseVeinCleanupFeature.replacementForNoiseVein(
            Blocks.GOLD_ORE.defaultBlockState(),
            16
        ));
        assertNull(VanillaNoiseVeinCleanupFeature.replacementForNoiseVein(
            Blocks.STONE.defaultBlockState(),
            16
        ));
    }
}
