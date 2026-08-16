// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.material;

import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;

/** Stable semantic capability/property attached to a material. */
public record MaterialTag(NamespacedId id) implements Comparable<MaterialTag> {
    public MaterialTag(String namespace, String path) {
        this(new NamespacedId(namespace, path));
    }

    public static MaterialTag gt6Modern(String path) {
        return new MaterialTag(Gt6ModernCore.MOD_ID, path);
    }

    @Override
    public int compareTo(MaterialTag other) {
        return id.compareTo(other.id);
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
