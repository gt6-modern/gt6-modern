// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;

/** Stable identity for a material; safe to persist as its namespaced string. */
public record MaterialId(NamespacedId value) implements Comparable<MaterialId> {
    public MaterialId(String namespace, String path) {
        this(new NamespacedId(namespace, path));
    }

    public static MaterialId parse(String value) {
        return new MaterialId(NamespacedId.parse(value));
    }

    public static MaterialId gt6Modern(String path) {
        return new MaterialId(Gt6ModernCore.MOD_ID, path);
    }

    @Override
    public int compareTo(MaterialId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
