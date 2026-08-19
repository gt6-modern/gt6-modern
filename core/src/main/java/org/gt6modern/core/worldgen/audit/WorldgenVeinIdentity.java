// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import java.util.Objects;
import org.gt6modern.core.worldgen.OreVeinId;

/** Stable candidate-region identity exported by a GT6 replacement audit. */
public record WorldgenVeinIdentity(
    int regionX,
    int regionZ,
    OreVeinId definitionId,
    long identitySeed
) implements Comparable<WorldgenVeinIdentity> {
    public WorldgenVeinIdentity {
        Objects.requireNonNull(definitionId, "definitionId");
    }

    @Override
    public int compareTo(WorldgenVeinIdentity other) {
        int xOrder = Integer.compare(regionX, other.regionX);
        if (xOrder != 0) {
            return xOrder;
        }
        int zOrder = Integer.compare(regionZ, other.regionZ);
        return zOrder != 0 ? zOrder : definitionId.compareTo(other.definitionId);
    }
}
