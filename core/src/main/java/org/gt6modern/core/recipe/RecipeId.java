// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.recipe;

import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.registry.NamespacedId;

/** Stable identity for one processing recipe. */
public record RecipeId(NamespacedId value) implements Comparable<RecipeId> {
    public RecipeId(String namespace, String path) {
        this(new NamespacedId(namespace, path));
    }

    public static RecipeId parse(String value) {
        return new RecipeId(NamespacedId.parse(value));
    }

    public static RecipeId gt6Modern(String path) {
        return new RecipeId(Gt6ModernCore.MOD_ID, path);
    }

    @Override
    public int compareTo(RecipeId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
