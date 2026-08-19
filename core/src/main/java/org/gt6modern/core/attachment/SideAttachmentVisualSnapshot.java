// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Minimal client projection, versioned independently of complete persistence. */
public record SideAttachmentVisualSnapshot(
    int schemaVersion,
    long sourceRevision,
    Map<AttachmentSide, AttachmentVisual> attachments
) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public SideAttachmentVisualSnapshot {
        if (schemaVersion <= 0) {
            throw new IllegalArgumentException(
                "Attachment visual schema version must be positive: " + schemaVersion
            );
        }
        if (sourceRevision < 0) {
            throw new IllegalArgumentException(
                "Attachment source revision must not be negative: " + sourceRevision
            );
        }
        Objects.requireNonNull(attachments, "attachments");
        if (attachments.size() > AttachmentSide.stableOrder().size()) {
            throw new IllegalArgumentException("Too many visual side attachments");
        }
        EnumMap<AttachmentSide, AttachmentVisual> copy = new EnumMap<>(AttachmentSide.class);
        attachments.forEach((side, visual) -> copy.put(
            Objects.requireNonNull(side, "visual attachment side"),
            Objects.requireNonNull(visual, "visual attachment")
        ));
        attachments = Collections.unmodifiableMap(copy);
    }

    public static SideAttachmentVisualSnapshot current(
        long sourceRevision,
        Map<AttachmentSide, AttachmentVisual> attachments
    ) {
        return new SideAttachmentVisualSnapshot(
            CURRENT_SCHEMA_VERSION,
            sourceRevision,
            attachments
        );
    }
}
