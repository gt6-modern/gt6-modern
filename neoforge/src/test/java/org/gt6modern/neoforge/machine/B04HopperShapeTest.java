// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

class B04HopperShapeTest {

    private static final ResourceLocation HOPPER_8000190 =
            ResourceLocation.parse("gt6modern:machine/storage_item/8000190");
    private static final ResourceLocation HOPPER_8200191 =
            ResourceLocation.parse("gt6modern:machine/storage_item/8200191");

    private static CatalogHopperBlock block(ResourceLocation id) {
        return (CatalogHopperBlock) Gt6Blocks.machineBlocks().get(id).get();
    }

    private static BlockState state(CatalogHopperBlock block, Direction facing, MachineVisualState visual) {
        return block.defaultBlockState()
                .setValue(BlockStateProperties.FACING, facing)
                .setValue(MachineBlock.VISUAL_STATE, visual);
    }

    @Test
    void supportShapeMatchesOnlyUpFace() {
        EnumProperty<Direction> facing = BlockStateProperties.FACING;
        EnumProperty<MachineVisualState> visual = MachineBlock.VISUAL_STATE;
        for (ResourceLocation id : new ResourceLocation[]{HOPPER_8000190, HOPPER_8200191}) {
            CatalogHopperBlock block = block(id);
            for (Direction dir : facing.getPossibleValues()) {
                for (MachineVisualState vs : visual.getPossibleValues()) {
                    BlockState state = state(block, dir, vs);
                    for (Direction face : Direction.values()) {
                        for (SupportType type : SupportType.values()) {
                            boolean expected = face == Direction.UP;
                            boolean actual = state.isFaceSturdy(
                                    EmptyBlockGetter.INSTANCE, BlockPos.ZERO, face, type);
                            assertEquals(expected, actual,
                                    "isFaceSturdy mismatch for " + id + " facing=" + dir
                                            + " visual=" + vs + " face=" + face + " type=" + type);
                        }
                    }
                }
            }
        }
    }

    @Test
    void collisionOutlineLightAndDefaultFacing() {
        for (ResourceLocation id : new ResourceLocation[]{HOPPER_8000190, HOPPER_8200191}) {
            CatalogHopperBlock block = block(id);
            for (Direction dir : BlockStateProperties.FACING.getPossibleValues()) {
                for (MachineVisualState vs : MachineBlock.VISUAL_STATE.getPossibleValues()) {
                    BlockState state = state(block, dir, vs);
                    VoxelShape collision = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                    VoxelShape outline = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                    assertFalse(Shapes.joinIsNotEmpty(collision, Shapes.block(), BooleanOp.NOT_SAME),
                            "collision not full cube for " + id + " facing=" + dir + " visual=" + vs);
                    assertFalse(Shapes.joinIsNotEmpty(outline, Shapes.block(), BooleanOp.NOT_SAME),
                            "outline not full cube for " + id + " facing=" + dir + " visual=" + vs);
                    assertEquals(3, state.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO),
                            "light block mismatch for " + id + " facing=" + dir + " visual=" + vs);
                }
            }
            assertSame(Direction.DOWN, block.defaultBlockState().getValue(BlockStateProperties.FACING),
                    "default FACING mismatch for " + id);
        }
    }
}
