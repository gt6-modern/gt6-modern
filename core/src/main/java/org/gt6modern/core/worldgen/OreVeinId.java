// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;

/** Stable semantic identity for an ore-vein definition. */
public record OreVeinId(NamespacedId value) implements Comparable<OreVeinId> {
    public OreVeinId(String namespace, String path) {
        this(new NamespacedId(namespace, path));
    }

    public static OreVeinId parse(String value) {
        return new OreVeinId(NamespacedId.parse(value));
    }

    public static OreVeinId gt6Modern(String path) {
        return new OreVeinId(Gt6ModernCore.MOD_ID, path);
    }

    @Override
    public int compareTo(OreVeinId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
