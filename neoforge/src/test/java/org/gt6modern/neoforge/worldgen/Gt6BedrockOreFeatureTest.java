// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.worldgen.OverworldBedrockOres;
import org.junit.jupiter.api.Test;

class Gt6BedrockOreFeatureTest {
    @Test
    void netherTrailsUseTheLegacyWaterLevelRatherThanTheModernSeaLevel() {
        assertEquals(31, Gt6BedrockOreFeature.trailWaterLevel(Level.NETHER, 63));
        assertEquals(63, Gt6BedrockOreFeature.trailWaterLevel(Level.OVERWORLD, 63));
    }

    @Test
    void anchorUsesOnlyTheDimensionMinimumBuildHeight() {
        assertEquals(-64, Gt6BedrockOreFeature.floorAnchorY(-64));
        assertEquals(0, Gt6BedrockOreFeature.floorAnchorY(0));
    }

    @Test
    void winnerPlacementForwardsExactFlowerAndRockSemantics() {
        var winner = OverworldBedrockOres.catalog().definitions().getFirst();
        assertTrue(Gt6BedrockOreFeature.placeIndicatorFlowers(
            winner,
            (flower, indicatorRocks) -> {
                assertEquals(winner.indicatorFlower(), flower);
                assertEquals(winner.indicatorRocks(), indicatorRocks);
                return 1;
            }
        ));
        assertFalse(Gt6BedrockOreFeature.placeIndicatorFlowers(
            winner, (flower, indicatorRocks) -> 0
        ));
    }

    @Test
    void flowerTargetKeepsLegacyEasyReplaceableLeavesLane() {
        assertFalse(Blocks.OAK_LEAVES.defaultBlockState().canBeReplaced());
        assertFalse(BedrockIndicatorFlowerPlacement.isReplaceableAbove(
            Blocks.OAK_LEAVES.defaultBlockState(), false
        ));
        assertTrue(BedrockIndicatorFlowerPlacement.isReplaceableAbove(
            Blocks.OAK_LEAVES.defaultBlockState(), true
        ));
        assertTrue(BedrockIndicatorFlowerPlacement.isReplaceableAbove(
            Blocks.SHORT_GRASS.defaultBlockState(), false
        ));
        assertFalse(BedrockIndicatorFlowerPlacement.isReplaceableAbove(
            Blocks.STONE.defaultBlockState(), false
        ));
    }
}
