// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.Objects;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;

/** Stable semantic identity for a fluid, independent of a platform registry object. */
public record FluidId(NamespacedId value) implements Comparable<FluidId> {
    public FluidId {
        Objects.requireNonNull(value, "value");
    }

    public FluidId(String namespace, String path) {
        this(new NamespacedId(namespace, path));
    }

    public static FluidId parse(String value) {
        return new FluidId(NamespacedId.parse(value));
    }

    public static FluidId gt6Modern(String path) {
        return new FluidId(Gt6ModernCore.MOD_ID, path);
    }

    @Override
    public int compareTo(FluidId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
