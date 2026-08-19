// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Objects;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;

/** Stable semantic identity for a GT6 energy family. */
public record EnergyTypeId(NamespacedId value) implements Comparable<EnergyTypeId> {
    public EnergyTypeId {
        Objects.requireNonNull(value, "value");
    }

    public EnergyTypeId(String namespace, String path) {
        this(new NamespacedId(namespace, path));
    }

    public static EnergyTypeId parse(String value) {
        return new EnergyTypeId(NamespacedId.parse(value));
    }

    public static EnergyTypeId gt6Modern(String path) {
        return new EnergyTypeId(Gt6ModernCore.MOD_ID, path);
    }

    @Override
    public int compareTo(EnergyTypeId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
