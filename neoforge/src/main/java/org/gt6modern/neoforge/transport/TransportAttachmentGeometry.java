// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;

/** BlockEntity-driven 2/16 face-panel geometry without blockstate multiplication. */
public final class TransportAttachmentGeometry {
    private static final Map<Direction, VoxelShape> PANELS = panels();

    private TransportAttachmentGeometry() {
    }

    public static VoxelShape shape(BlockGetter level, BlockPos pos, VoxelShape base) {
        VoxelShape result = base;
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof SideAttachmentHost host)) {
            return result;
        }
        boolean clientSide = level instanceof Level actualLevel && actualLevel.isClientSide;
        for (Direction direction : Direction.values()) {
            if (host.attachments().visibleVisuals(clientSide).containsKey(
                    AttachmentDirections.attachmentSide(direction)
                )) {
                result = Shapes.or(result, PANELS.get(direction));
            }
        }
        return result.optimize();
    }

    static VoxelShape panel(Direction direction) {
        return PANELS.get(direction);
    }

    private static Map<Direction, VoxelShape> panels() {
        Map<Direction, VoxelShape> panels = new java.util.EnumMap<>(Direction.class);
        panels.put(Direction.DOWN, Block.box(0, 0, 0, 16, 2, 16));
        panels.put(Direction.UP, Block.box(0, 14, 0, 16, 16, 16));
        panels.put(Direction.NORTH, Block.box(0, 0, 0, 16, 16, 2));
        panels.put(Direction.SOUTH, Block.box(0, 0, 14, 16, 16, 16));
        panels.put(Direction.WEST, Block.box(0, 0, 0, 2, 16, 16));
        panels.put(Direction.EAST, Block.box(14, 0, 0, 16, 16, 16));
        return Map.copyOf(panels);
    }
}
