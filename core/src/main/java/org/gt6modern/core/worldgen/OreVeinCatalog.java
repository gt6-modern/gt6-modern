// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Immutable, stable-ID-ordered catalog for scope and weight selection.
 * Ordering is observable behavior ({@link #selectDefault} partitions the
 * weighted roll interval along it); stable-ID order is the ratified modern
 * order per decision D131 - do not change it without a new decision.
 */
public final class OreVeinCatalog {
    private final List<OreVeinDefinition> definitions;

    public OreVeinCatalog(Collection<OreVeinDefinition> definitions) {
        Objects.requireNonNull(definitions, "definitions");
        TreeMap<OreVeinId, OreVeinDefinition> byId = new TreeMap<>();
        for (OreVeinDefinition definition : definitions) {
            Objects.requireNonNull(definition, "definitions must not contain null");
            OreVeinDefinition existing = byId.putIfAbsent(definition.id(), definition);
            if (existing != null) {
                throw new IllegalArgumentException("Duplicate ore-vein ID: " + definition.id());
            }
        }
        this.definitions = List.copyOf(byId.values());
    }

    public List<OreVeinDefinition> definitions() {
        return definitions;
    }

    public boolean isBiomeAgnostic() {
        return definitions.stream()
            .allMatch(definition -> definition.placementScope().isBiomeAgnostic());
    }

    public List<OreVeinDefinition> matching(WorldgenLocation location) {
        Objects.requireNonNull(location, "location");
        return definitions.stream()
            .filter(definition -> definition.placementScope().matches(location))
            .toList();
    }

    public List<OreVeinDefinition> defaultEnabled(WorldgenLocation location) {
        return matching(location).stream()
            .filter(OreVeinDefinition::enabledByDefault)
            .toList();
    }

    public long defaultSelectionWeight(WorldgenLocation location) {
        long total = 0;
        for (OreVeinDefinition definition : defaultEnabled(location)) {
            total = Math.addExact(total, definition.selectionWeight());
        }
        return total;
    }

    /**
     * Selects from standard half-open weighted intervals using a caller-supplied roll.
     * The future platform adapter remains responsible for deterministic random seeding.
     */
    public OreVeinDefinition selectDefault(WorldgenLocation location, long weightedRoll) {
        List<OreVeinDefinition> candidates = new ArrayList<>(defaultEnabled(location));
        long totalWeight = defaultSelectionWeight(location);
        if (totalWeight == 0) {
            throw new NoSuchElementException("No default-enabled ore veins match location");
        }
        if (weightedRoll < 0 || weightedRoll >= totalWeight) {
            throw new IllegalArgumentException(
                "Weighted roll must be in [0, " + totalWeight + ")"
            );
        }

        long remaining = weightedRoll;
        for (OreVeinDefinition candidate : candidates) {
            if (remaining < candidate.selectionWeight()) {
                return candidate;
            }
            remaining -= candidate.selectionWeight();
        }
        throw new IllegalStateException("Weighted selection exhausted a validated interval");
    }
}
