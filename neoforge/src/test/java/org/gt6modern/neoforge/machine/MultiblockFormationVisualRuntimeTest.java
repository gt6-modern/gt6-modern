// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

import org.gt6modern.core.multiblock.MultiblockFormationCheck;
import org.gt6modern.core.multiblock.MultiblockFormationVisuals;
import org.gt6modern.core.multiblock.MultiblockFormationResult;
import org.gt6modern.core.multiblock.MultiblockPartSpec;
import org.gt6modern.core.multiblock.StarterMultiblockStructures;
import org.junit.jupiter.api.Test;

/**
 * H03 S10 focused tests: formation-transition reporting and the pure
 * world-space mapping used by the formation particle burst.
 */
class MultiblockFormationVisualRuntimeTest {

    private static MultiblockFormationCheck.Probe perfect() {
        return (dx, dy, dz, spec) -> spec.kind() == MultiblockPartSpec.Kind.AIR
                ? MultiblockFormationResult.Material.AIR
                : MultiblockFormationResult.Material.MATCHING_PART;
    }

    private static MultiblockFormationCheck.Probe brokenAt(int bx, int by, int bz) {
        return (dx, dy, dz, spec) -> (dx == bx && dy == by && dz == bz
                && spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART)
                        ? MultiblockFormationResult.Material.AIR
                        : perfect().at(dx, dy, dz, spec);
    }

    @Test
    void formationFlipReportsFormedThenConsumesToNone() {
        MultiblockControllerRuntime rt =
                new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        BlockPos pos = BlockPos.ZERO;
        assertEquals(MultiblockControllerRuntime.FormationTransition.NONE, rt.consumeTransition());

        assertTrue(rt.recheck(perfect(), pos, Direction.SOUTH).formed());
        assertEquals(MultiblockControllerRuntime.FormationTransition.FORMED, rt.consumeTransition());
        assertEquals(MultiblockControllerRuntime.FormationTransition.NONE, rt.consumeTransition(),
                "transition is one-shot");

        // Staying formed reports nothing.
        assertTrue(rt.recheck(perfect(), pos, Direction.SOUTH).formed());
        assertEquals(MultiblockControllerRuntime.FormationTransition.NONE, rt.consumeTransition());
    }

    @Test
    void breakReportsUnformedTransition() {
        MultiblockControllerRuntime rt =
                new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        BlockPos pos = BlockPos.ZERO;
        rt.recheck(perfect(), pos, Direction.SOUTH);
        rt.consumeTransition();

        assertFalse(rt.recheck(brokenAt(0, -1, 0), pos, Direction.SOUTH).formed());
        assertEquals(MultiblockControllerRuntime.FormationTransition.UNFORMED, rt.consumeTransition());
    }

    @Test
    void deserializationReportsNoTransition() {
        MultiblockControllerRuntime source =
                new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        source.recheck(perfect(), BlockPos.ZERO, Direction.SOUTH);
        CompoundTag saved = source.save();
        assertTrue(saved.contains("formed_v1"));

        MultiblockControllerRuntime restored =
                new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        restored.load(saved);
        assertTrue(restored.formedState().formed());
        assertEquals(MultiblockControllerRuntime.FormationTransition.NONE,
                restored.consumeTransition(),
                "chunk load must not fire the formation visual");
    }

    @Test
    void feedbackCentersRotateWithFacingAndCoverEveryPart() {
        BlockPos controller = new BlockPos(100, 64, -50);
        var definition = StarterMultiblockStructures.cokeOven();
        int expectedCells = MultiblockFormationVisuals.feedbackCells(definition).size();
        assertEquals(26, expectedCells, "26 fire bricks + controller");

        List<double[]> south = MultiblockFormationEffects.feedbackCenters(
                controller, Direction.SOUTH, definition);
        assertEquals(expectedCells, south.size());
        // Spec (0, 0, 2) (far face cell) stays two blocks +z under SOUTH, centered in its cell.
        double[] forward = null;
        for (double[] center : south) {
            if (center[0] == controller.getX() + 0.5 && center[1] == controller.getY() + 0.5
                    && center[2] == controller.getZ() + 2.5) {
                forward = center;
            }
        }
        assertTrue(forward != null, "spec (0,0,2) maps to +z under SOUTH");

        List<double[]> east = MultiblockFormationEffects.feedbackCenters(
                controller, Direction.EAST, definition);
        boolean eastForward = false;
        for (double[] center : east) {
            if (center[0] == controller.getX() + 2.5 && center[1] == controller.getY() + 0.5
                    && center[2] == controller.getZ() + 0.5) {
                eastForward = true;
            }
        }
        assertTrue(eastForward, "spec (0,0,2) maps to +x under EAST");
        // Centers sit at block centers, no duplicates.
        long distinct = south.stream()
                .map(c -> c[0] + "|" + c[1] + "|" + c[2]).distinct().count();
        assertEquals(south.size(), distinct);
    }
}
