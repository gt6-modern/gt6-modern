// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Complete persistent attachment state; transport revisions remain transient. */
public record SideAttachmentSetSnapshot(
    int schemaVersion,
    Map<AttachmentSide, SideAttachment> attachments
) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public SideAttachmentSetSnapshot {
        if (schemaVersion <= 0) {
            throw new IllegalArgumentException(
                "Attachment schema version must be positive: " + schemaVersion
            );
        }
        Objects.requireNonNull(attachments, "attachments");
        if (attachments.size() > AttachmentSide.stableOrder().size()) {
            throw new IllegalArgumentException("Too many side attachments");
        }
        EnumMap<AttachmentSide, SideAttachment> copy = new EnumMap<>(AttachmentSide.class);
        attachments.forEach((side, attachment) -> copy.put(
            Objects.requireNonNull(side, "attachment side"),
            Objects.requireNonNull(attachment, "attachment")
        ));
        attachments = Collections.unmodifiableMap(copy);
    }

    public static SideAttachmentSetSnapshot current(
        Map<AttachmentSide, SideAttachment> attachments
    ) {
        return new SideAttachmentSetSnapshot(CURRENT_SCHEMA_VERSION, attachments);
    }
}
