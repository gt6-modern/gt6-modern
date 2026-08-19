// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Objects;

/** Client-safe identity plus the behavior's explicitly selected visual fields. */
public record AttachmentVisual(AttachmentId id, AttachmentFields fields) {
    public AttachmentVisual {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(fields, "fields");
    }
}
