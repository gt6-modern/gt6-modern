// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.Map;
import java.util.Set;
import org.gt6modern.core.registry.NamespacedId;

/** Registry-encoded added components and explicitly removed defaults. */
public record RecipeComponentPatch(Map<NamespacedId, String> added, Set<NamespacedId> removed) {
    public static final RecipeComponentPatch EMPTY = new RecipeComponentPatch(Map.of(), Set.of());
    public RecipeComponentPatch {
        added = java.util.Collections.unmodifiableMap(new java.util.TreeMap<>(added));
        removed = java.util.Collections.unmodifiableSet(new java.util.TreeSet<>(removed));
        if (added.keySet().stream().anyMatch(removed::contains)) {
            throw new IllegalArgumentException("A component cannot be added and removed");
        }
        if (added.values().stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("Null component value");
        }
    }
}
