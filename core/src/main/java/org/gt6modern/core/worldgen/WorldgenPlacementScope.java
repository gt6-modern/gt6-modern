// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Stable dimension/biome selectors without numeric legacy dimension IDs.
 * Empty biome inclusion sets mean every biome not explicitly excluded.
 */
public record WorldgenPlacementScope(
    Set<NamespacedId> dimensionIds,
    Set<NamespacedId> dimensionTags,
    Set<NamespacedId> biomeIds,
    Set<NamespacedId> biomeTags,
    Set<NamespacedId> excludedBiomeIds,
    Set<NamespacedId> excludedBiomeTags
) {
    public WorldgenPlacementScope {
        dimensionIds = immutableIds(dimensionIds, "dimensionIds");
        dimensionTags = immutableIds(dimensionTags, "dimensionTags");
        biomeIds = immutableIds(biomeIds, "biomeIds");
        biomeTags = immutableIds(biomeTags, "biomeTags");
        excludedBiomeIds = immutableIds(excludedBiomeIds, "excludedBiomeIds");
        excludedBiomeTags = immutableIds(excludedBiomeTags, "excludedBiomeTags");

        if (dimensionIds.isEmpty() && dimensionTags.isEmpty()) {
            throw new IllegalArgumentException(
                "Worldgen placement requires a dimension ID or dimension tag"
            );
        }
        if (!Collections.disjoint(biomeIds, excludedBiomeIds)) {
            throw new IllegalArgumentException("A biome ID cannot be both included and excluded");
        }
        if (!Collections.disjoint(biomeTags, excludedBiomeTags)) {
            throw new IllegalArgumentException("A biome tag cannot be both included and excluded");
        }
    }

    public static WorldgenPlacementScope dimensions(Set<NamespacedId> dimensionIds) {
        return new WorldgenPlacementScope(
            dimensionIds,
            Set.of(),
            Set.of(),
            Set.of(),
            Set.of(),
            Set.of()
        );
    }

    public boolean matches(WorldgenLocation location) {
        Objects.requireNonNull(location, "location");
        boolean dimensionMatches = dimensionIds.contains(location.dimensionId())
            || intersects(dimensionTags, location.dimensionTags());
        if (!dimensionMatches) {
            return false;
        }

        boolean biomeIncluded = biomeIds.isEmpty() && biomeTags.isEmpty()
            || biomeIds.contains(location.biomeId())
            || intersects(biomeTags, location.biomeTags());
        boolean biomeExcluded = excludedBiomeIds.contains(location.biomeId())
            || intersects(excludedBiomeTags, location.biomeTags());
        return biomeIncluded && !biomeExcluded;
    }

    /**
     * Returns whether matching this scope can be decided without sampling a biome.
     * This is useful to world-generation adapters that must not query chunks outside
     * the currently available generation region.
     */
    public boolean isBiomeAgnostic() {
        return biomeIds.isEmpty()
            && biomeTags.isEmpty()
            && excludedBiomeIds.isEmpty()
            && excludedBiomeTags.isEmpty();
    }

    private static boolean intersects(Set<NamespacedId> first, Set<NamespacedId> second) {
        return first.stream().anyMatch(second::contains);
    }

    private static Set<NamespacedId> immutableIds(Set<NamespacedId> ids, String name) {
        Objects.requireNonNull(ids, name);
        if (ids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(name + " must not contain null");
        }
        return Collections.unmodifiableSet(new TreeSet<>(ids));
    }
}
