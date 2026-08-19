// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.Objects;
import org.gt6modern.core.registry.NamespacedId;

/** Stable semantic fluid classification, independent of platform data-pack tags. */
public record FluidTag(NamespacedId value) implements Comparable<FluidTag> {
    public FluidTag {
        Objects.requireNonNull(value, "value");
    }

    public FluidTag(String namespace, String path) {
        this(new NamespacedId(namespace, path));
    }

    public static FluidTag gt6Modern(String path) {
        return new FluidTag("gt6modern", path);
    }

    @Override
    public int compareTo(FluidTag other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
