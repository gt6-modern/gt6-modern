// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.Objects;
import net.minecraft.core.Direction;
import org.gt6modern.core.attachment.AttachmentSide;

/** Explicit bridge between Minecraft directions and stable semantic side names. */
public final class AttachmentDirections {
    private AttachmentDirections() {
    }

    public static AttachmentSide attachmentSide(Direction direction) {
        return AttachmentSide.parse(Objects.requireNonNull(direction, "direction").getName());
    }

    public static Direction direction(AttachmentSide side) {
        Direction direction = Direction.byName(
            Objects.requireNonNull(side, "side").serializedName()
        );
        if (direction == null) {
            throw new IllegalArgumentException("Unknown Minecraft direction for " + side);
        }
        return direction;
    }
}
