// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class ItemPipelineToolInteractionTest {
    @Test void everyFaceCenterAndQuarterBoundaryKeepsClickedDirection() {
        for (Direction face : Direction.values()) {
            for (double first : new double[] {0.25, 0.5, 0.75}) {
                for (double second : new double[] {0.25, 0.5, 0.75}) {
                    assertEquals(face, target(face, first, second));
                }
            }
        }
    }
    @Test void allFaceCornersSelectOppositeAndEdgesSelectTheirPhysicalDirection() {
        for (Direction face : Direction.values()) {
            for (double first : new double[] {0.1, 0.9}) {
                for (double second : new double[] {0.1, 0.9}) assertEquals(face.getOpposite(), target(face, first, second));
            }
            Direction firstLow = face.getAxis() == Direction.Axis.X ? Direction.NORTH : Direction.WEST;
            Direction secondLow = face.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.DOWN;
            assertEquals(firstLow, target(face, 0.1, 0.5));
            assertEquals(firstLow.getOpposite(), target(face, 0.9, 0.5));
            assertEquals(secondLow, target(face, 0.5, 0.1));
            assertEquals(secondLow.getOpposite(), target(face, 0.5, 0.9));
        }
    }
    private static Direction target(Direction face, double a, double b) {
        BlockPos position = new BlockPos(-20, 70, 33);
        Vec3 local = switch (face.getAxis()) {
            case X -> new Vec3(face == Direction.EAST ? 1 : 0, b, a);
            case Y -> new Vec3(a, face == Direction.UP ? 1 : 0, b);
            case Z -> new Vec3(a, b, face == Direction.SOUTH ? 1 : 0);
        };
        return ItemPipelineToolInteraction.wrenchFacing(new BlockHitResult(Vec3.atLowerCornerOf(position).add(local), face, position, false), position);
    }
}
