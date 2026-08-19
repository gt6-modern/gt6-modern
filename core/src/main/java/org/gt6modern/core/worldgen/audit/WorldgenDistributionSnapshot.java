// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import java.util.List;
import java.util.Objects;
import org.gt6modern.core.registry.NamespacedId;

/** Immutable, machine-readable semantic result independent of Minecraft I/O. */
public record WorldgenDistributionSnapshot(
    int schemaVersion,
    WorldgenAuditMode mode,
    long seed,
    NamespacedId dimensionId,
    String configurationDigest,
    WorldgenAuditBounds bounds,
    int yBandWidth,
    List<WorldgenOreCount> counts,
    List<WorldgenVeinIdentity> veins,
    long observedOreBlocks,
    String deterministicDigest
) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public WorldgenDistributionSnapshot {
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported worldgen audit schema: " + schemaVersion
            );
        }
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(dimensionId, "dimensionId");
        Objects.requireNonNull(configurationDigest, "configurationDigest");
        Objects.requireNonNull(bounds, "bounds");
        Objects.requireNonNull(counts, "counts");
        Objects.requireNonNull(veins, "veins");
        Objects.requireNonNull(deterministicDigest, "deterministicDigest");
        if (!configurationDigest.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException(
                "Worldgen configuration digest must be lowercase SHA-256"
            );
        }
        if (yBandWidth <= 0) {
            throw new IllegalArgumentException("Worldgen Y-band width must be positive");
        }
        if (observedOreBlocks < 0) {
            throw new IllegalArgumentException("Observed ore count must not be negative");
        }
        if (!deterministicDigest.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException(
                "Worldgen deterministic digest must be lowercase SHA-256"
            );
        }
        counts = counts.stream().sorted().toList();
        veins = veins.stream().sorted().toList();
        long counted = counts.stream().mapToLong(WorldgenOreCount::count).sum();
        if (counted != observedOreBlocks) {
            throw new IllegalArgumentException(
                "Observed ore total does not match count buckets"
            );
        }
    }

    public long blockTotal(NamespacedId blockId) {
        Objects.requireNonNull(blockId, "blockId");
        return counts.stream()
            .filter(count -> count.blockId().equals(blockId))
            .mapToLong(WorldgenOreCount::count)
            .sum();
    }

    public long blockTotal(Iterable<NamespacedId> blockIds) {
        Objects.requireNonNull(blockIds, "blockIds");
        long total = 0;
        for (NamespacedId blockId : blockIds) {
            total = Math.addExact(total, blockTotal(blockId));
        }
        return total;
    }
}
