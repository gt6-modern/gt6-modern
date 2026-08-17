// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.Objects;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/** Stable semantic identity for one material-specific transport type. */
public record TransportType(
    NamespacedId id,
    TransportFamilyId familyId,
    MaterialId materialId
) implements Comparable<TransportType> {
    public TransportType {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(familyId, "familyId");
        Objects.requireNonNull(materialId, "materialId");
    }

    @Override
    public int compareTo(TransportType other) {
        return id.compareTo(other.id);
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
