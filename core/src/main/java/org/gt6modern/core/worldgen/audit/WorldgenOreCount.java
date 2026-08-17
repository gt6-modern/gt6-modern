// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import java.util.Objects;
import org.gt6modern.core.registry.NamespacedId;

/** One exact block/Y-band/biome bucket in a world-generation report. */
public record WorldgenOreCount(
    NamespacedId blockId,
    WorldgenYBand yBand,
    NamespacedId biomeId,
    long count
) implements Comparable<WorldgenOreCount> {
    public WorldgenOreCount {
        Objects.requireNonNull(blockId, "blockId");
        Objects.requireNonNull(yBand, "yBand");
        Objects.requireNonNull(biomeId, "biomeId");
        if (count <= 0) {
            throw new IllegalArgumentException("Worldgen ore count must be positive");
        }
    }

    @Override
    public int compareTo(WorldgenOreCount other) {
        int blockOrder = blockId.compareTo(other.blockId);
        if (blockOrder != 0) {
            return blockOrder;
        }
        int bandOrder = yBand.compareTo(other.yBand);
        return bandOrder != 0 ? bandOrder : biomeId.compareTo(other.biomeId);
    }
}
