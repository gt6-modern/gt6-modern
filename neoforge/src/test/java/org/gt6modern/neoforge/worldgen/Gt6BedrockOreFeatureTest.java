// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.worldgen.BedrockOreDefinition;
import org.gt6modern.core.worldgen.NetherBedrockOres;
import org.gt6modern.core.worldgen.OverworldBedrockOres;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockDrops;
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
    void winnerPlacementForwardsExactFlowerAndPayloadSemantics() {
        var winner = OverworldBedrockOres.catalog().definitions().getFirst();
        assertTrue(Gt6BedrockOreFeature.placeIndicatorMarkers(
            winner,
            (flower, rockPayload) -> {
                assertEquals(winner.indicatorFlower(), flower);
                assertEquals(Gt6BedrockOreFeature.rockPayload(winner), rockPayload);
                return 1;
            }
        ));
        assertFalse(Gt6BedrockOreFeature.placeIndicatorMarkers(
            winner, (flower, rockPayload) -> 0
        ));
    }

    /**
     * Legacy {@code tRocks}: the payload exists exactly when the deposit has
     * indicator rocks enabled and the vein material has a modern carrier form.
     * Both active catalogs must carry at least one, otherwise the whole rock
     * lane would be dead code — the flowerless Nether entries in particular
     * exist only for their indicator rocks.
     */
    @Test
    void rockPayloadMirrorsLegacyTRocksAcrossTheActiveCatalog() {
        int overworld = verifyRockPayloads(OverworldBedrockOres.catalog().definitions());
        int nether = verifyRockPayloads(NetherBedrockOres.catalog().definitions());
        assertTrue(overworld > 0,
            "no active Overworld deposit carries an indicator-rock payload");
        assertTrue(nether > 0,
            "no active Nether deposit carries an indicator-rock payload");
    }

    private static int verifyRockPayloads(List<BedrockOreDefinition> definitions) {
        int carried = 0;
        for (var definition : definitions) {
            var payload = Gt6BedrockOreFeature.rockPayload(definition);
            if (!definition.indicatorRocks()) {
                assertTrue(payload.isEmpty(),
                    "rocks disabled must mean no payload: " + definition.id());
                continue;
            }
            if (StoneLayerIndicatorRockDrops.supports(definition.primaryMaterial())) {
                assertEquals(java.util.Optional.of(definition.primaryMaterial()), payload,
                    "carried payload must be the deposit's vein material: " + definition.id());
                carried++;
            } else {
                assertTrue(payload.isEmpty(),
                    "an uncarried material must not produce a payload: " + definition.id());
            }
        }
        return carried;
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
