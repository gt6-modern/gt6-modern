// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;

/** Legacy-compatible face-local click coordinates normalized to a 16 by 16 grid. */
public final class AttachmentFaceCoordinates {
    private AttachmentFaceCoordinates() {
    }

    public static Cell fromHit(Direction side, BlockPos pos, BlockHitResult hit) {
        double x = clamp(hit.getLocation().x - pos.getX());
        double y = clamp(hit.getLocation().y - pos.getY());
        double z = clamp(hit.getLocation().z - pos.getZ());
        return fromLocal(side, x, y, z);
    }

    static Cell fromLocal(Direction side, double x, double y, double z) {
        double u;
        double v;
        switch (side) {
            case DOWN -> {
                u = x;
                v = 1.0 - z;
            }
            case UP -> {
                u = x;
                v = z;
            }
            case NORTH -> {
                u = 1.0 - x;
                v = 1.0 - y;
            }
            case SOUTH -> {
                u = x;
                v = 1.0 - y;
            }
            case WEST -> {
                u = z;
                v = 1.0 - y;
            }
            case EAST -> {
                u = 1.0 - z;
                v = 1.0 - y;
            }
            default -> throw new IllegalArgumentException("Unknown attachment face: " + side);
        }
        return new Cell(cell(u), cell(v));
    }

    private static int cell(double coordinate) {
        return Math.min(15, Math.max(0, (int) Math.floor(clamp(coordinate) * 16.0)));
    }

    private static double clamp(double coordinate) {
        return Math.min(Math.nextDown(1.0), Math.max(0.0, coordinate));
    }

    public record Cell(int u, int v) {
        public Cell {
            if (u < 0 || u > 15 || v < 0 || v > 15) {
                throw new IllegalArgumentException("Attachment cell outside 0..15");
            }
        }
    }
}
