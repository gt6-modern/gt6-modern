// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable small-ore catalog that deliberately preserves legacy
 * registration order: the legacy chunk generator iterated its small-ore
 * lists in registration order, so the shared roll order is part of the
 * observable behavior.
 */
public final class SmallOreCatalog {
    /** Deterministic source of per-chunk rolls, mirroring {@code Random#nextInt}. */
    @FunctionalInterface
    public interface ChunkRollSource {
        int nextInt(int bound);
    }

    /** One planned small-ore block position in chunk-local coordinates. */
    public record PlannedSmallOre(SmallOreDefinition definition, int localX, int y, int localZ) {
    }

    private final List<SmallOreDefinition> definitions;

    public SmallOreCatalog(Collection<SmallOreDefinition> definitions) {
        Objects.requireNonNull(definitions, "definitions");
        List<SmallOreDefinition> ordered = new ArrayList<>();
        Set<org.gt6modern.core.registry.NamespacedId> seen = new HashSet<>();
        for (SmallOreDefinition definition : definitions) {
            Objects.requireNonNull(definition, "definitions must not contain null");
            if (!seen.add(definition.id())) {
                throw new IllegalArgumentException(
                    "Duplicate small-ore ID: " + definition.id()
                );
            }
            ordered.add(definition);
        }
        this.definitions = List.copyOf(ordered);
    }

    public List<SmallOreDefinition> definitions() {
        return definitions;
    }

    public boolean isBiomeAgnostic() {
        return definitions.stream()
            .allMatch(definition -> definition.placementScope().isBiomeAgnostic());
    }

    /**
     * Plans every small-ore position of one chunk, mirroring the legacy
     * per-definition loop (WorldgenOresSmall.java L59-63) roll-for-roll:
     * for each default-enabled matching definition the chunk generates
     * {@code max(1, amount/2 + nextInt(1+amount)/2)} blocks at
     * {@code nextInt(16)} x, {@code minY + nextInt(max(1, maxY-minY))} y and
     * {@code nextInt(16)} z. Legacy draw order per block is x, y, z.
     */
    public List<PlannedSmallOre> plan(
        WorldgenLocation location,
        ChunkRollSource random
    ) {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(random, "random");
        List<PlannedSmallOre> positions = new ArrayList<>();
        for (SmallOreDefinition definition : definitions) {
            if (!definition.enabledByDefault()
                || !definition.placementScope().matches(location)) {
                continue;
            }
            int count = Math.max(
                1,
                definition.amount() / 2 + random.nextInt(1 + definition.amount()) / 2
            );
            int height = Math.max(
                1,
                definition.maximumYExclusive() - definition.minimumYInclusive()
            );
            for (int index = 0; index < count; index++) {
                int localX = random.nextInt(16);
                int y = definition.minimumYInclusive() + random.nextInt(height);
                int localZ = random.nextInt(16);
                positions.add(new PlannedSmallOre(definition, localX, y, localZ));
            }
        }
        return positions;
    }
}
