// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** One concrete legacy cover registration or behavior-only attachment definition. */
public record AttachmentCatalogEntry(
    AttachmentId id,
    String legacyClass,
    AttachmentKind kind,
    AttachmentHostRequirement hostRequirement,
    Optional<NamespacedId> itemId,
    Optional<String> legacyIdentity,
    Optional<String> parameterExpression,
    long parameterValue,
    String sourceEntryKey,
    int sourceLine
) implements Comparable<AttachmentCatalogEntry> {
    public AttachmentCatalogEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(legacyClass, "legacyClass");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(hostRequirement, "hostRequirement");
        itemId = itemId == null ? Optional.empty() : itemId;
        legacyIdentity = legacyIdentity == null ? Optional.empty() : legacyIdentity;
        parameterExpression = parameterExpression == null ? Optional.empty() : parameterExpression;
        Objects.requireNonNull(sourceEntryKey, "sourceEntryKey");
        if (legacyClass.isBlank() || parameterValue < 0 || sourceEntryKey.isBlank() || sourceLine <= 0) {
            throw new IllegalArgumentException("Invalid attachment definition: " + id);
        }
    }

    @Override
    public int compareTo(AttachmentCatalogEntry other) {
        return id.compareTo(other.id);
    }
}
