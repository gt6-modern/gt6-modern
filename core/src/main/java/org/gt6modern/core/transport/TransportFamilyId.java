// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.Objects;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;

/** Stable identity shared by transport types that may physically connect. */
public record TransportFamilyId(NamespacedId value)
        implements Comparable<TransportFamilyId> {
    public TransportFamilyId {
        Objects.requireNonNull(value, "value");
    }

    public static TransportFamilyId gt6Modern(String path) {
        return new TransportFamilyId(new NamespacedId(Gt6ModernCore.MOD_ID, path));
    }

    @Override
    public int compareTo(TransportFamilyId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
