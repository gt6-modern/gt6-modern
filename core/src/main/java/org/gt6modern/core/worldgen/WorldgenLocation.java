// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.registry.NamespacedId;

/** Platform-neutral dimension and biome identity supplied by the future adapter. */
public record WorldgenLocation(
    NamespacedId dimensionId,
    Set<NamespacedId> dimensionTags,
    NamespacedId biomeId,
    Set<NamespacedId> biomeTags
) {
    public WorldgenLocation {
        Objects.requireNonNull(dimensionId, "dimensionId");
        dimensionTags = immutableIds(dimensionTags, "dimensionTags");
        Objects.requireNonNull(biomeId, "biomeId");
        biomeTags = immutableIds(biomeTags, "biomeTags");
    }

    private static Set<NamespacedId> immutableIds(Set<NamespacedId> ids, String name) {
        Objects.requireNonNull(ids, name);
        if (ids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(name + " must not contain null");
        }
        return Collections.unmodifiableSet(new TreeSet<>(ids));
    }
}
