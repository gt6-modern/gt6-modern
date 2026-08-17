// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Objects;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;

/** Stable identity for one attachment behavior. */
public record AttachmentId(NamespacedId value) implements Comparable<AttachmentId> {
    public AttachmentId {
        Objects.requireNonNull(value, "value");
    }

    public static AttachmentId gt6Modern(String path) {
        return new AttachmentId(new NamespacedId(Gt6ModernCore.MOD_ID, path));
    }

    public static AttachmentId parse(String value) {
        return new AttachmentId(NamespacedId.parse(value));
    }

    @Override
    public int compareTo(AttachmentId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
