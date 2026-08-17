// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Objects;

/** One installed attachment with behavior-owned configuration and mutable semantic state. */
public record SideAttachment(
    AttachmentId id,
    AttachmentFields configuration,
    AttachmentFields state
) {
    public SideAttachment {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(state, "state");
    }

    public static SideAttachment emptyState(AttachmentId id) {
        return new SideAttachment(id, AttachmentFields.empty(), AttachmentFields.empty());
    }

    public SideAttachment withConfiguration(AttachmentFields configuration) {
        return new SideAttachment(id, configuration, state);
    }

    public SideAttachment withState(AttachmentFields state) {
        return new SideAttachment(id, configuration, state);
    }
}
