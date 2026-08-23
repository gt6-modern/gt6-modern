// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.registry.NamespacedId;

/** Reviewed T127G-W-F1 registration from legacy {@code overworld.rocks}. */
public final class OverworldSurfaceRocks {
    public static final NamespacedId ID = new NamespacedId(
        "gt6modern",
        "overworld_surface_rocks"
    );
    public static final SurfaceRockDefinition DEFINITION = new SurfaceRockDefinition(
        ID,
        2,
        3
    );

    private OverworldSurfaceRocks() {
    }
}
