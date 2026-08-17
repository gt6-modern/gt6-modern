// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** The authoritative result of dispatching one interaction hook. */
public record AttachmentInteractionResult(
    boolean handled,
    SideAttachment attachment,
    Optional<NamespacedId> feedbackId
) {
    public AttachmentInteractionResult {
        Objects.requireNonNull(attachment, "attachment");
        Objects.requireNonNull(feedbackId, "feedbackId");
        if (!handled && feedbackId.isPresent()) {
            throw new IllegalArgumentException("Ignored interactions cannot emit feedback");
        }
    }

    public static AttachmentInteractionResult ignored(SideAttachment attachment) {
        return new AttachmentInteractionResult(false, attachment, Optional.empty());
    }

    public static AttachmentInteractionResult handled(SideAttachment attachment) {
        return new AttachmentInteractionResult(true, attachment, Optional.empty());
    }

    public static AttachmentInteractionResult handled(
        SideAttachment attachment,
        NamespacedId feedbackId
    ) {
        return new AttachmentInteractionResult(
            true,
            attachment,
            Optional.of(feedbackId)
        );
    }
}
