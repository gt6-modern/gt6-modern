// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.form;

import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;

/** Stable identity for an ore/material form, independent of any Minecraft Item. */
public record MaterialFormId(NamespacedId value) implements Comparable<MaterialFormId> {
    public MaterialFormId(String namespace, String path) {
        this(new NamespacedId(namespace, path));
    }

    public static MaterialFormId parse(String value) {
        return new MaterialFormId(NamespacedId.parse(value));
    }

    public static MaterialFormId gt6Modern(String path) {
        return new MaterialFormId(Gt6ModernCore.MOD_ID, path);
    }

    @Override
    public int compareTo(MaterialFormId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
