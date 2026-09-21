// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import org.gt6modern.core.multiblock.MultiblockFormedState;
import org.junit.jupiter.api.Test;

class MultiblockStructureRuntimeTest {

    @Test
    void southFacingIsTheIdentityRotation() {
        BlockPos base = new BlockPos(10, 64, -4);
        assertEquals(base.offset(1, 2, 3), MultiblockStructureRuntime.offset(base, Direction.SOUTH, 1, 2, 3));
    }

    @Test
    void rotationsMapDefinitionZOntoTheFacing() {
        BlockPos base = BlockPos.ZERO;
        // Definition +Z must land on the facing normal for all horizontal facings.
        assertTrue(MultiblockStructureRuntime.offset(base, Direction.SOUTH, 0, 0, 1).equals(new BlockPos(0, 0, 1)));
        assertTrue(MultiblockStructureRuntime.offset(base, Direction.NORTH, 0, 0, 1).equals(new BlockPos(0, 0, -1)));
        assertTrue(MultiblockStructureRuntime.offset(base, Direction.EAST, 0, 0, 1).equals(new BlockPos(1, 0, 0)));
        assertTrue(MultiblockStructureRuntime.offset(base, Direction.WEST, 0, 0, 1).equals(new BlockPos(-1, 0, 0)));
    }

    @Test
    void rotationPreservesOffsetsAndLengths() {
        BlockPos base = BlockPos.ZERO;
        for (Direction facing : new Direction[] {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST}) {
            BlockPos rotated = MultiblockStructureRuntime.offset(base, facing, 2, 5, 1);
            assertEquals(5, rotated.getY());
            int length = rotated.getX() * rotated.getX() + rotated.getZ() * rotated.getZ();
            assertEquals(5, length, "xz length of (2,1) must be preserved for " + facing);
        }
    }

    @Test
    void formedStateTagRoundTrip() {
        MultiblockFormedState formed = MultiblockFormedState.of(777, 3);
        CompoundTag tag = MultiblockStructureRuntime.saveFormedState(formed);
        MultiblockFormedState back = MultiblockStructureRuntime.loadFormedState(tag);
        assertTrue(back.formed());
        assertEquals(777, back.design());
        assertEquals(3, back.mode());
    }

    @Test
    void missingOrEmptyTagLoadsAsUnformed() {
        assertFalse(MultiblockStructureRuntime.loadFormedState(null).formed());
        assertFalse(MultiblockStructureRuntime.loadFormedState(new CompoundTag()).formed());
    }

    @Test
    void verticalFacingsFallBackToDefinitionSpace() {
        BlockPos base = new BlockPos(1, 1, 1);
        assertEquals(base.offset(1, 2, 3), MultiblockStructureRuntime.offset(base, Direction.UP, 1, 2, 3));
        assertEquals(base.offset(1, 2, 3), MultiblockStructureRuntime.offset(base, Direction.DOWN, 1, 2, 3));
    }
}
