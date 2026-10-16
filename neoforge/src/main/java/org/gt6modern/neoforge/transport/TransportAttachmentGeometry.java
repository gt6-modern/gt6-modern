// SPDX-License-Identifier: AGPL-3.0-or-later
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
        var owner = level.getBlockEntity(pos);
        if (org.gt6modern.neoforge.attachment.PressureValveCoverHosts.supports(owner)
                && owner instanceof SideAttachmentHost host) {
            boolean clientSide = level instanceof Level actual && actual.isClientSide;
            for (var visual : host.attachments().visibleVisuals(clientSide).values())
                if (org.gt6modern.core.attachment.PressureValveCoverProfile.find(visual.id()).isPresent()) return Shapes.block();
        }
        return collisionShape(level, pos, base);
    }
    public static VoxelShape collisionShape(BlockGetter level, BlockPos pos, VoxelShape base) {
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
                result = Shapes.or(result,
                    org.gt6modern.core.attachment.PressureValveCoverProfile.find(host.attachments().visibleVisuals(clientSide)
                        .get(AttachmentDirections.attachmentSide(direction)).id()).isPresent()
                        ? valve(direction) : PANELS.get(direction));
            }
        }
        return result.optimize();
    }

    public static VoxelShape valve(Direction direction) {
        return switch (direction) {
            case DOWN -> Block.box(6, 0, 6, 10, 8, 10);
            case UP -> Block.box(6, 8, 6, 10, 16, 10);
            case NORTH -> Block.box(6, 6, 0, 10, 10, 8);
            case SOUTH -> Block.box(6, 6, 8, 10, 10, 16);
            case WEST -> Block.box(0, 6, 6, 8, 10, 10);
            case EAST -> Block.box(8, 6, 6, 16, 10, 10);
        };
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
