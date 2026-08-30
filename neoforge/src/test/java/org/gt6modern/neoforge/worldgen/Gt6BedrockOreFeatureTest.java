// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.level.Level;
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
    void winnerPlacementIsLinkedToTheFlowerAdapter() throws Exception {
        String source = java.nio.file.Files.readString(
            java.nio.file.Path.of(
                "src/main/java/org/gt6modern/neoforge/worldgen/Gt6BedrockOreFeature.java"
            )
        );
        assertEquals(true, source.contains(
            "BedrockIndicatorFlowerPlacement.place("
        ));
        assertEquals(true, source.contains("winner.indicatorFlower()"));
    }
}
