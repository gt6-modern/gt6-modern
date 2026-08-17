// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.List;
import java.util.Objects;

/** The six stable physical faces available to a side attachment. */
public enum AttachmentSide {
    DOWN("down"),
    UP("up"),
    NORTH("north"),
    SOUTH("south"),
    WEST("west"),
    EAST("east");

    private static final List<AttachmentSide> STABLE_ORDER = List.of(values());
    private final String serializedName;

    AttachmentSide(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    public AttachmentSide opposite() {
        return switch (this) {
            case DOWN -> UP;
            case UP -> DOWN;
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case WEST -> EAST;
            case EAST -> WEST;
        };
    }

    public static List<AttachmentSide> stableOrder() {
        return STABLE_ORDER;
    }

    public static AttachmentSide parse(String serializedName) {
        Objects.requireNonNull(serializedName, "serializedName");
        for (AttachmentSide side : STABLE_ORDER) {
            if (side.serializedName.equals(serializedName)) {
                return side;
            }
        }
        throw new IllegalArgumentException("Unknown attachment side: " + serializedName);
    }
}
