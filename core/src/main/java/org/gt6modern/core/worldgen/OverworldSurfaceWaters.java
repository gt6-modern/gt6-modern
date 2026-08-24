// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 10 (D097): the three legacy surface-water replacement
 * registrations (Loader_Worldgen.java L576-L578):
 *
 * <pre>
 * new WorldgenOcean("ocean.seawater"  , ...); // IT IS IMPORTANT THAT OCEAN COMES BEFORE RIVER AND SWAMP!!!
 * new WorldgenRiver("river.riverwater", ...); // ... RIVER AFTER OCEAN AND BEFORE SWAMP ...
 * new WorldgenSwamp ("swamp.dirtywater", ...); // ... SWAMP AFTER RIVER AND OCEAN ...
 * </pre>
 *
 * <p>Each pass scans every column of the chunk from the sea level down,
 * replaces every water block above the first opaque block with the GT fluid
 * block of the pass (the first replaced cell goes through the placement
 * gate in legacy, the rest are direct storage writes - the modern feature
 * performs plain {@code setBlock}s; the legacy gate was a flow-tick guard,
 * D097). The swamp pass additionally accepts blocks that are already GT
 * water (legacy {@code BlockWaterlike}) when the column's biome is swamp,
 * letting swamp water overwrite river/ocean water (the registration-order
 * contract above).</p>
 */
public final class OverworldSurfaceWaters {
    /** The kind of a surface-water pass. */
    public enum Kind {
        /** Loader_Worldgen.java L576, WorldgenOcean (BIOMES_OCEAN gate). */
        OCEAN(DecorBiomeGroup.OCEAN, "gt6modern:sea_water"),
        /** Loader_Worldgen.java L577, WorldgenRiver (BIOMES_RIVER and not BIOMES_OCEAN). */
        RIVER(DecorBiomeGroup.RIVER, "gt6modern:riverwater"),
        /** Loader_Worldgen.java L578, WorldgenSwamp (BIOMES_SWAMP gate). */
        SWAMP(DecorBiomeGroup.SWAMP, "gt6modern:water_dirty");

        private final DecorBiomeGroup biomeGroup;
        private final NamespacedId blockId;

        Kind(DecorBiomeGroup biomeGroup, String blockId) {
            this.biomeGroup = biomeGroup;
            this.blockId = NamespacedId.parse(blockId);
        }

        /** The biome tag gate of the pass. */
        public DecorBiomeGroup biomeGroup() {
            return biomeGroup;
        }

        /** The GT fluid block this pass rewrites water columns into. */
        public NamespacedId blockId() {
            return blockId;
        }
    }

    /** The three passes in legacy registration order (ocean, river, swamp). */
    public static final List<Kind> PASSES = List.of(Kind.OCEAN, Kind.RIVER, Kind.SWAMP);

    /** The registration names, legacy order (audit lock). */
    public static final List<String> REGISTRATION_NAMES =
        List.of("ocean.seawater", "river.riverwater", "swamp.dirtywater");

    private OverworldSurfaceWaters() {
    }
}
