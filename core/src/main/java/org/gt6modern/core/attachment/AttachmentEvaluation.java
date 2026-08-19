// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Optional;

/** Tick result used by machine and pipe hosts. */
public record AttachmentEvaluation(
    int redstoneSignal,
    boolean activeThisTick,
    AttachmentTransferDirection direction,
    long transferLimit,
    AttachmentRuntimeAction action,
    Optional<Boolean> requestedHostOn,
    int selectedMode,
    int sourceSlot,
    int targetSlot
) {
    public AttachmentEvaluation {
        if (redstoneSignal < 0 || redstoneSignal > 15 || transferLimit < 0
                || selectedMode < 0 || selectedMode > 15 || sourceSlot < -1 || targetSlot < -1) {
            throw new IllegalArgumentException("Invalid attachment evaluation");
        }
        if (direction == null || action == null || requestedHostOn == null) {
            throw new NullPointerException("Attachment evaluation fields");
        }
    }
}
