// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import org.gt6modern.core.attachment.AttachmentHostRequirement;

/** A BlockEntity that owns the six-side attachment component. */
public interface SideAttachmentHost {
    SideAttachmentComponent attachments();

    default boolean supportsAttachment(AttachmentHostRequirement requirement) {
        return requirement == AttachmentHostRequirement.ANY_TICKING
            || requirement == AttachmentHostRequirement.RUNNING_STATE;
    }
}
