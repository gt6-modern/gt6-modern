// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;

/** Stable identity for a processing recipe family. */
public record RecipeMapId(NamespacedId value) implements Comparable<RecipeMapId> {
    public RecipeMapId(String namespace, String path) {
        this(new NamespacedId(namespace, path));
    }

    public static RecipeMapId parse(String value) {
        return new RecipeMapId(NamespacedId.parse(value));
    }

    public static RecipeMapId gt6Modern(String path) {
        return new RecipeMapId(Gt6ModernCore.MOD_ID, path);
    }

    @Override
    public int compareTo(RecipeMapId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
