// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;

/** One deterministic, terrain-approved surface-rock placement. */
public record SurfaceRockPlacement(
    int x,
    int y,
    int z,
    SurfaceRockPayload payload
) implements Comparable<SurfaceRockPlacement> {
    public SurfaceRockPlacement {
        Objects.requireNonNull(payload, "payload");
    }

    @Override
    public int compareTo(SurfaceRockPlacement other) {
        int xOrder = Integer.compare(x, other.x);
        if (xOrder != 0) {
            return xOrder;
        }
        int zOrder = Integer.compare(z, other.z);
        if (zOrder != 0) {
            return zOrder;
        }
        int yOrder = Integer.compare(y, other.y);
        return yOrder != 0 ? yOrder : payload.compareTo(other.payload);
    }
}
