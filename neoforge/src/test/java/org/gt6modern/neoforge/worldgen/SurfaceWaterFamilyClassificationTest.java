// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.worldgen.SurfaceWaterColumnPlanner;
import org.junit.jupiter.api.Test;

/** CW-1/D127 platform classification coverage for modern water-bearing hosts. */
class SurfaceWaterFamilyClassificationTest {

    @Test
    void vanillaAquaticPlantFamilyIsWaterButNeverAReplacementTarget() {
        for (BlockState state : List.of(
            Blocks.SEAGRASS.defaultBlockState(),
            Blocks.TALL_SEAGRASS.defaultBlockState(),
            Blocks.KELP.defaultBlockState(),
            Blocks.KELP_PLANT.defaultBlockState(),
            Blocks.BUBBLE_COLUMN.defaultBlockState()
        )) {
            assertPreservedWater(state);
        }
    }

    @Test
    void representativeWaterloggedStructureHostsArePreservedWater() {
        for (BlockState state : List.of(
            waterlogged(Blocks.CHEST.defaultBlockState()),
            waterlogged(Blocks.OAK_SIGN.defaultBlockState()),
            waterlogged(Blocks.OAK_STAIRS.defaultBlockState())
        )) {
            assertPreservedWater(state);
        }
    }

    @Test
    void onlyBareVanillaWaterAndAcceptedGtSurfaceWaterAreReplaceable() {
        SurfaceWaterColumnPlanner.Cell vanilla = Gt6SurfaceWaterFeature.classify(
            Blocks.WATER.defaultBlockState(), true, false, false
        );
        assertEquals(SurfaceWaterColumnPlanner.CellKind.WATER, vanilla.kind());
        assertTrue(vanilla.replaceable());

        SurfaceWaterColumnPlanner.Cell acceptedGtWater = Gt6SurfaceWaterFeature.classify(
            Blocks.AIR.defaultBlockState(), false, false, true
        );
        assertEquals(SurfaceWaterColumnPlanner.CellKind.WATER, acceptedGtWater.kind());
        assertTrue(acceptedGtWater.replaceable());

        SurfaceWaterColumnPlanner.Cell dryChest = Gt6SurfaceWaterFeature.classify(
            Blocks.CHEST.defaultBlockState(), false, false, false
        );
        assertEquals(SurfaceWaterColumnPlanner.CellKind.OTHER, dryChest.kind());
        assertFalse(dryChest.replaceable());
    }

    @Test
    void acceptedGtSurfaceWaterWinsOverGenericWaterFamilyPreservation() {
        SurfaceWaterColumnPlanner.Cell acceptedGtWater =
            Gt6SurfaceWaterFeature.classify(
                Blocks.SEAGRASS.defaultBlockState(), true, false, true
            );

        assertEquals(SurfaceWaterColumnPlanner.CellKind.WATER, acceptedGtWater.kind());
        assertTrue(acceptedGtWater.replaceable());
    }

    private static BlockState waterlogged(BlockState state) {
        return state.setValue(BlockStateProperties.WATERLOGGED, true);
    }

    private static void assertPreservedWater(BlockState state) {
        SurfaceWaterColumnPlanner.Cell classified = Gt6SurfaceWaterFeature.classify(
            state, true, false, false
        );
        assertEquals(SurfaceWaterColumnPlanner.CellKind.WATER, classified.kind());
        assertFalse(classified.replaceable());
    }
}
