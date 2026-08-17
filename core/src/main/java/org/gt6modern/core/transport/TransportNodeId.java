// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.Objects;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Stable platform-neutral identity for one transport node at a world position.
 *
 * <p>The NeoForge adapter may map a dimension ResourceLocation and BlockPos to
 * these plain values without leaking either platform type into core.</p>
 */
public record TransportNodeId(
    NamespacedId dimensionId,
    int x,
    int y,
    int z
) implements Comparable<TransportNodeId> {
    public TransportNodeId {
        Objects.requireNonNull(dimensionId, "dimensionId");
    }

    public TransportNodeId(String dimensionId, int x, int y, int z) {
        this(NamespacedId.parse(dimensionId), x, y, z);
    }

    @Override
    public int compareTo(TransportNodeId other) {
        int comparison = dimensionId.compareTo(other.dimensionId);
        if (comparison != 0) {
            return comparison;
        }
        comparison = Integer.compare(x, other.x);
        if (comparison != 0) {
            return comparison;
        }
        comparison = Integer.compare(y, other.y);
        return comparison != 0 ? comparison : Integer.compare(z, other.z);
    }

    @Override
    public String toString() {
        return dimensionId + "[" + x + "," + y + "," + z + "]";
    }
}
