// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable bedrock-ore catalog that deliberately preserves legacy
 * registration order: the legacy chunk generator iterated the
 * {@code GEN_FLOOR} lists in registration order and rolled each definition in
 * turn, so the roll order is part of the observable behavior.
 */
public final class BedrockOreCatalog {
    /** Deterministic source of per-chunk rolls, mirroring {@code Random#nextInt}. */
    @FunctionalInterface
    public interface ChunkRollSource {
        int nextInt(int bound);
    }

    private final List<BedrockOreDefinition> definitions;

    public BedrockOreCatalog(Collection<BedrockOreDefinition> definitions) {
        Objects.requireNonNull(definitions, "definitions");
        List<BedrockOreDefinition> ordered = new ArrayList<>();
        Set<org.gt6modern.core.registry.NamespacedId> seen = new HashSet<>();
        for (BedrockOreDefinition definition : definitions) {
            Objects.requireNonNull(definition, "definitions must not contain null");
            if (!seen.add(definition.id())) {
                throw new IllegalArgumentException(
                    "Duplicate bedrock-ore ID: " + definition.id()
                );
            }
            ordered.add(definition);
        }
        this.definitions = List.copyOf(ordered);
    }

    public List<BedrockOreDefinition> definitions() {
        return definitions;
    }

    public boolean isBiomeAgnostic() {
        return definitions.stream()
            .allMatch(definition -> definition.placementScope().isBiomeAgnostic());
    }

    /**
     * Rolls every default-enabled matching definition in registration order,
     * exactly like the legacy per-chunk loop: each definition draws
     * {@code nextInt(probability)} and wins on a zero draw. Multiple
     * definitions may win the same chunk (legacy had no mutual-exclusion latch
     * between bedrock ores; the {@code CAN_GENERATE_BEDROCK_ORE} latch only
     * closed for the later fluid-spring generator, which is not migrated yet).
     */
    public List<BedrockOreDefinition> roll(
        WorldgenLocation location,
        ChunkRollSource random
    ) {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(random, "random");
        List<BedrockOreDefinition> winners = new ArrayList<>();
        for (BedrockOreDefinition definition : definitions) {
            if (!definition.enabledByDefault()
                || !definition.placementScope().matches(location)) {
                continue;
            }
            if (random.nextInt(definition.probabilityPerChunk()) == 0) {
                winners.add(definition);
            }
        }
        return winners;
    }
}
