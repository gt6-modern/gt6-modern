// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.attachment.AttachmentSide;

/** Pure hit layout and redstone state of the source's two-sided, 28-slot bookshelf. */
public final class BookshelfState {
    public static final int SLOT_COUNT = 28;
    public static final int SLOT_LIMIT = 1;
    public static final int BUTTON_TICKS = 120;
    private static final double INNER_MIN = 1.0 / 16.0;
    private static final double INNER_MAX = 15.0 / 16.0;

    private int countdown;

    public int countdown() { return countdown; }
    public int signal() { return countdown == 0 ? 0 : 15; }

    /** Repeated button clicks restart the complete source pulse, including from a latch. */
    public void button() { countdown = BUTTON_TICKS; }

    /** A lever or redstone torch turns any active pulse/latch off. */
    public void toggle() { countdown = countdown == 0 ? -1 : 0; }

    /** Returns true only when the weak output changes, so the caller can notify neighbors. */
    public boolean tick() {
        return countdown > 0 && --countdown == 0;
    }

    /** The platform owns the versioned inventory schema; this restores its signal field. */
    public void load(int savedCountdown) {
        if (savedCountdown < -1 || savedCountdown > BUTTON_TICKS) {
            throw new IllegalArgumentException("Invalid bookshelf countdown: " + savedCountdown);
        }
        countdown = savedCountdown;
    }

    /**
     * Slot 0..13 is the facing side and 14..27 its reverse; each has a top row first.
     * Coordinates follow UT.Code.getFacingCoordsClicked's top-left origin and clamping.
     * The inclusive one-pixel border and reversed seven-column index are intentional.
     */
    public static int slotIndex(AttachmentSide facing, AttachmentSide hit,
            double localX, double localY, double localZ) {
        Objects.requireNonNull(facing, "facing");
        Objects.requireNonNull(hit, "hit");
        if (facing == AttachmentSide.UP || facing == AttachmentSide.DOWN
                || (hit != facing && hit != facing.opposite())) {
            return -1;
        }
        double u = switch (hit) {
            case NORTH -> 1 - localX;
            case SOUTH -> localX;
            case WEST -> localZ;
            case EAST -> 1 - localZ;
            default -> throw new IllegalStateException("Horizontal bookshelf face required");
        };
        double v = 1 - localY;
        u = Math.min(0.99, Math.max(0, u));
        v = Math.min(0.99, Math.max(0, v));
        if (!(u >= INNER_MIN && u <= INNER_MAX && v >= INNER_MIN && v <= INNER_MAX)) {
            return -1;
        }
        int column = Math.clamp((int) Math.floor(8 * (u - INNER_MIN)), 0, 6);
        return (hit == facing ? 0 : 14) + (v < 0.5 ? 6 : 13) - column;
    }

    /** Registered display items outside the source normal/enchantment sets add no points. */
    public static float enchantPower(int normalBooks, int enchantedBooks) {
        if (normalBooks < 0 || enchantedBooks < 0
                || normalBooks > SLOT_COUNT || enchantedBooks > SLOT_COUNT - normalBooks) {
            throw new IllegalArgumentException("Books exceed the bookshelf's 28 single-item slots");
        }
        return (normalBooks + 2 * enchantedBooks) / 12.0F;
    }
}
