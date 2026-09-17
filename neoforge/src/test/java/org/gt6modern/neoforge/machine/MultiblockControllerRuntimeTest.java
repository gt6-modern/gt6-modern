// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import org.gt6modern.core.multiblock.MultiblockControllerLink;
import org.gt6modern.core.multiblock.MultiblockFormationCheck;
import org.gt6modern.core.multiblock.MultiblockFormationResult;
import org.gt6modern.core.multiblock.MultiblockFormedState;
import org.gt6modern.core.multiblock.MultiblockPartSpec;
import org.gt6modern.core.multiblock.StarterMultiblockStructures;
import org.junit.jupiter.api.Test;

class MultiblockControllerRuntimeTest {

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
    void formedRecheckBindsExactlyThePartCells() {
        MultiblockControllerRuntime rt =
                new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        BlockPos pos = new BlockPos(100, 64, -50);
        assertTrue(rt.recheck(perfect(), pos, Direction.EAST).formed());

        assertTrue(rt.formedState().formed());
        assertEquals(25, rt.boundCount());
        assertEquals(Set.of(), rt.lastDiff().removed());

        // The facing-rotated image of spec cell (-1,-1,0) must be bound.
        BlockPos cell = MultiblockStructureRuntime.offset(pos, Direction.EAST, -1, -1, 0);
        assertTrue(rt.isBound(cell.asLong()),
                "every part cell must be bound after a formed re-check");
        assertTrue(rt.boundCount() == 25);
    }

    @Test
    void brokenRecheckUnbindsEverythingAndReportsRemovals() {
        MultiblockControllerRuntime rt =
                new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        BlockPos pos = BlockPos.ZERO;
        rt.recheck(perfect(), pos, Direction.SOUTH);
        assertEquals(25, rt.boundCount());

        MultiblockFormationResult r = rt.recheck(brokenAt(0, -1, 0), pos, Direction.SOUTH);
        assertFalse(r.formed());
        assertFalse(rt.formedState().formed());
        assertEquals(0, rt.boundCount());
        assertEquals(25, rt.lastDiff().removed().size());
        assertEquals(MultiblockFormedState.UNFORMED, rt.formedState());
    }

    @Test
    void rebindAfterRepairReportsOnlyTheAdds() {
        MultiblockControllerRuntime rt =
                new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        BlockPos pos = BlockPos.ZERO;
        rt.recheck(brokenAt(1, 1, 2), pos, Direction.SOUTH);
        rt.recheck(perfect(), pos, Direction.SOUTH);
        assertTrue(rt.formedState().formed());
        assertEquals(25, rt.boundCount());
        MultiblockControllerLink.Diff d = rt.lastDiff();
        assertEquals(25, d.added().size());
        assertTrue(d.removed().isEmpty());
    }

    @Test
    void desiredPositionsFollowTheFacing() {
        MultiblockControllerRuntime rt =
                new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        BlockPos pos = BlockPos.ZERO;
        long eastCell = MultiblockStructureRuntime.offset(pos, Direction.EAST, 0, -1, 2).asLong();
        long northCell = MultiblockStructureRuntime.offset(pos, Direction.NORTH, 0, -1, 2).asLong();
        Set<Long> north = rt.desiredPartPositions(pos, Direction.NORTH);
        Set<Long> south = rt.desiredPartPositions(pos, Direction.SOUTH);
        Set<Long> east = rt.desiredPartPositions(pos, Direction.EAST);
        // spec (0,-1,2) (far face of the box) lands on a different world cell per facing.
        assertEquals(25, north.size());
        assertEquals(25, south.size());
        assertEquals(25, east.size());
        assertTrue(east.contains(eastCell), "spec (0,-1,2) maps onto +x under EAST");
        assertFalse(south.contains(eastCell), "under SOUTH the same cell stays on +z");
        assertTrue(north.contains(northCell), "under NORTH the box extends over -z");
        assertFalse(south.contains(northCell), "under SOUTH no cell is at -z");
    }

    @Test
    void isBoundDelegatesToTheLink() {
        MultiblockControllerRuntime rt =
                new MultiblockControllerRuntime(StarterMultiblockStructures.cokeOven());
        BlockPos pos = BlockPos.ZERO;
        rt.recheck(perfect(), pos, Direction.SOUTH);
        assertFalse(rt.isBound(MultiblockStructureRuntime.offset(pos, Direction.SOUTH, 0, 0, 1).asLong()),
                "the interior air cell must never be bound as a part");
    }
}
