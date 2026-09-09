// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.registry.NamespacedId;

/** Actual item identity, effective matching state, and lossless component patch. */
public record RecipeItemStack(NamespacedId itemId, long itemCount,
    Set<NamespacedId> tags, Map<NamespacedId, String> components,
    RecipeComponentPatch componentPatch, Optional<MaterialFormVariant> materialForm) {
    /** Explicit physical empty slot; consumers opt in instead of compacting an inventory. */
    public static RecipeItemStack emptySlot() {
        return new RecipeItemStack(NamespacedId.parse("minecraft:air"), 0,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
    public RecipeItemStack {
        java.util.Objects.requireNonNull(itemId, "itemId");
        java.util.Objects.requireNonNull(componentPatch, "componentPatch");
        java.util.Objects.requireNonNull(materialForm, "materialForm");
        if (itemCount < 0 || itemCount == 0 && (!itemId.equals(NamespacedId.parse("minecraft:air"))
                || !tags.isEmpty() || !components.isEmpty() || !componentPatch.equals(RecipeComponentPatch.EMPTY)
                || materialForm.isPresent())) throw new IllegalArgumentException("Only a physical empty slot may have zero count");
        tags = java.util.Collections.unmodifiableSet(new java.util.TreeSet<>(tags));
        components = java.util.Collections.unmodifiableMap(new java.util.TreeMap<>(components));
        if (components.values().stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("Null effective component");
        }
    }
}
