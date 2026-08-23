// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.worldgen.SurfaceRockPayload;
import org.gt6modern.neoforge.block.SurfaceRockVariant;
import org.junit.jupiter.api.Test;

class OverworldSurfaceRockFeatureTest {
    @Test
    void scanStartsAtTheHeightmapSurfaceAndStopsAtTheHighestWaterBlock() {
        assertEquals(99, OverworldSurfaceRockFeature.upperScanY(100, 320));
        assertEquals(319, OverworldSurfaceRockFeature.upperScanY(400, 320));
        assertEquals(62, OverworldSurfaceRockFeature.lowerScanY(-64, 63));
        assertEquals(48, OverworldSurfaceRockFeature.lowerScanY(48, 32));
    }

    @Test
    void farmlandAndFluidsStopWhileTreesAndNonFullBlocksAreSkipped() {
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.STOP,
            classify(Blocks.FARMLAND)
        );
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.STOP,
            classify(Blocks.WATER)
        );
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.SKIP,
            classifyTagged(Blocks.OAK_LOG, true, false)
        );
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.SKIP,
            classifyTagged(Blocks.OAK_LEAVES, false, true)
        );
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.SKIP,
            classify(Blocks.OAK_SLAB)
        );
        assertEquals(
            OverworldSurfaceRockFeature.ContactDecision.CONTACT,
            classify(Blocks.DIRT)
        );
    }

    @Test
    void aboveBlockMustBeDryAndReplaceable() {
        assertTrue(OverworldSurfaceRockFeature.isReplaceableAbove(
            Blocks.AIR.defaultBlockState()
        ));
        assertTrue(OverworldSurfaceRockFeature.isReplaceableAbove(
            Blocks.SHORT_GRASS.defaultBlockState()
        ));
        assertTrue(OverworldSurfaceRockFeature.isReplaceableAbove(
            Blocks.OAK_LEAVES.defaultBlockState(),
            true
        ));
        assertFalse(OverworldSurfaceRockFeature.isReplaceableAbove(
            Blocks.WATER.defaultBlockState()
        ));
        assertFalse(OverworldSurfaceRockFeature.isReplaceableAbove(
            Blocks.STONE.defaultBlockState()
        ));
    }

    @Test
    void corePayloadsMapExhaustivelyToBlockStateVariants() {
        assertEquals(
            SurfaceRockVariant.STONE_ROCK,
            OverworldSurfaceRockFeature.variantForPayload(SurfaceRockPayload.STONE_ROCK)
        );
        assertEquals(
            SurfaceRockVariant.FLINT,
            OverworldSurfaceRockFeature.variantForPayload(SurfaceRockPayload.FLINT)
        );
        assertEquals(
            SurfaceRockVariant.METEORIC_IRON_ROCK,
            OverworldSurfaceRockFeature.variantForPayload(
                SurfaceRockPayload.METEORIC_IRON_ROCK
            )
        );
        assertEquals(
            SurfaceRockVariant.METEORIC_IRON_RAW_ORE,
            OverworldSurfaceRockFeature.variantForPayload(
                SurfaceRockPayload.METEORIC_IRON_RAW_ORE
            )
        );
    }

    @Test
    void eligibilityUsesTheDedicatedBiomeTagDecision() {
        assertTrue(OverworldSurfaceRockFeature.isAllowedBiome(true));
        assertFalse(OverworldSurfaceRockFeature.isAllowedBiome(false));
    }

    private static OverworldSurfaceRockFeature.ContactDecision classify(
        net.minecraft.world.level.block.Block block
    ) {
        return OverworldSurfaceRockFeature.classifyContact(
            block.defaultBlockState(),
            EmptyBlockGetter.INSTANCE,
            BlockPos.ZERO
        );
    }

    private static OverworldSurfaceRockFeature.ContactDecision classifyTagged(
        net.minecraft.world.level.block.Block block,
        boolean log,
        boolean leaves
    ) {
        return OverworldSurfaceRockFeature.classifyContact(
            block.defaultBlockState(),
            EmptyBlockGetter.INSTANCE,
            BlockPos.ZERO,
            log,
            leaves
        );
    }
}
