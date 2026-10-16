// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import org.gt6modern.core.attachment.AttachmentSide;

public final class CompartmentDrawerLayout {
    public static final int COMPARTMENT_COUNT = 4;
    public static final int COMPARTMENT_SLOTS = 36;
    public static final int SLOT_COUNT = 144;

    // Exact CS.FACING_ROTATIONS rows: vertical fronts retain identity side mapping.
    private static final int[][] FACING_ROTATIONS = {
        {0, 1, 2, 3, 4, 5}, // DOWN
        {0, 1, 2, 3, 4, 5}, // UP
        {0, 1, 3, 5, 4, 2}, // NORTH
        {0, 1, 5, 3, 2, 4}, // SOUTH
        {0, 1, 2, 4, 3, 5}, // WEST
        {0, 1, 4, 2, 5, 3}  // EAST
    };

    private CompartmentDrawerLayout() {}

    public static int compartment(AttachmentSide facing, double hitX, double hitY, double hitZ) {
        if (facing == null) throw new IllegalArgumentException("facing must be specified");
        double x, y;
        switch (facing) {
            case DOWN: x = hitX; y = 1.0 - hitZ; break;
            case UP: x = hitX; y = hitZ; break;
            case NORTH: x = 1.0 - hitX; y = 1.0 - hitY; break;
            case SOUTH: x = hitX; y = 1.0 - hitY; break;
            case WEST: x = hitZ; y = 1.0 - hitY; break;
            case EAST: x = 1.0 - hitZ; y = 1.0 - hitY; break;
            default: throw new IllegalArgumentException("facing must be specified");
        }
        if (x < 0.0) x = 0.0; else if (x > 0.99) x = 0.99;
        if (y < 0.0) y = 0.0; else if (y > 0.99) y = 0.99;
        return (x > 0.5 ? 1 : 0) | (y > 0.5 ? 2 : 0);
    }

    public static int slotCount(AttachmentSide facing, AttachmentSide side, boolean sided) {
        if (facing == null) throw new IllegalArgumentException("facing must be specified");
        if (!sided || side == null) return SLOT_COUNT;
        int r = FACING_ROTATIONS[facing.ordinal()][side.ordinal()];
        if (r == 3 || r == 5) return SLOT_COUNT;
        return 72;
    }

    public static int globalSlot(AttachmentSide facing, AttachmentSide side, boolean sided, int viewSlot) {
        int count = slotCount(facing, side, sided);
        if (viewSlot < 0 || viewSlot >= count) throw new IndexOutOfBoundsException("viewSlot out of range");
        if (count == SLOT_COUNT) return viewSlot;
        int r = FACING_ROTATIONS[facing.ordinal()][side.ordinal()];
        if (r == 0) return 72 + viewSlot;
        if (r == 1) return viewSlot;
        if (r == 2) return viewSlot < 36 ? viewSlot : viewSlot + 36;
        if (r == 4) return viewSlot < 36 ? viewSlot + 36 : viewSlot + 72;
        return viewSlot;
    }

    public static int compartmentSlot(int compartment, int localSlot) {
        if (compartment < 0 || compartment >= COMPARTMENT_COUNT) throw new IndexOutOfBoundsException("compartment out of range");
        if (localSlot < 0 || localSlot >= COMPARTMENT_SLOTS) throw new IndexOutOfBoundsException("localSlot out of range");
        return compartment * COMPARTMENT_SLOTS + localSlot;
    }
}
