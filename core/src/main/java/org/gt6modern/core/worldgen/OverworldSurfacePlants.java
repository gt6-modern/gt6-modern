// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 10 (D097): the three legacy surface-plant registrations
 * (Loader_Worldgen.java L630-L633) in legacy order.
 */
public final class OverworldSurfacePlants {
    /** The three plant passes. */
    public enum Kind {
        /**
         * L630 (2, 2), WorldgenSticks: the amount carries the biome
         * multiplier (WOODS/SWAMP x3, RIVER/PLAINS/SAVANNA/"Wasteland
         * Forest" x2, TAIGA/MESA/WASTELANDS x1, otherwise 0 - L52-L60;
         * the extra dimensions' x2 branch is not Overworld, D097).
         */
        STICKS("sticks", 2, 2, NamespacedId.parse("gt6modern:sticks")),
        /**
         * L632 (16, 2), WorldgenGlowtus: JUNGLE/"Fire Swamp" biomes
         * (L52); a 16-variant aquatic flower placed one above a water
         * contact with air above (L58).
         */
        GLOWTUS("plant.glowtus", 16, 2, NamespacedId.parse("gt6modern:glowtus")),
        /**
         * L633 (1, 4), WorldgenBushes: not-FROZEN and PLAINS/WOODS (L53);
         * the bush core plus the random 4-direction spread with side
         * blocks (L60-L83); the berry is the BushesGT.MAP clean-install
         * default {@code Items.string} (CS.java L1590 - the map carries
         * exactly one entry, the string/cotton default, before mod
         * loaders extend it, D097).
         */
        BUSH("plant.bush", 1, 4, NamespacedId.parse("gt6modern:bush"));

        private final String registrationName;
        private final int amount;
        private final int probability;
        private final NamespacedId blockId;

        Kind(String registrationName, int amount, int probability, NamespacedId blockId) {
            this.registrationName = registrationName;
            this.amount = amount;
            this.probability = probability;
            this.blockId = blockId;
        }

        /** The legacy registration name. */
        public String registrationName() {
            return registrationName;
        }

        /** The WorldgenOnSurface base amount. */
        public int amount() {
            return amount;
        }

        /** The WorldgenOnSurface probability denominator. */
        public int probability() {
            return probability;
        }

        /** The modern plant block. */
        public NamespacedId blockId() {
            return blockId;
        }
    }

    /** The three passes in legacy registration order (audit lock). */
    public static final List<Kind> PLANTS = List.of(Kind.STICKS, Kind.GLOWTUS, Kind.BUSH);

    /**
     * The WorldgenSticks biome multiplier (WorldgenSticks.java L52-L60):
     * the first matching group in the legacy short-circuit order wins -
     * WOODS/SWAMP returns x3 immediately, the x2 group (RIVER/PLAINS/
     * SAVANNA/"Wasteland Forest") is sticky ({@code tCount = 2} but a
     * later WOODS/SWAMP still returns x3), and so is the x1 group
     * (TAIGA/MESA/WASTELANDS).
     *
     * @param woodsOrSwamp any chunk biome in WOODS or SWAMP
     * @param riverPlainsSavanna any chunk biome in RIVER, PLAINS, SAVANNA
     *        or the modded "Wasteland Forest" (no modern member)
     * @param taigaMesaWastelands any chunk biome in TAIGA, MESA or
     *        WASTELANDS (no modern member)
     * @return the amount multiplier 0/1/2/3
     */
    public static int sticksMultiplier(
        boolean woodsOrSwamp,
        boolean riverPlainsSavanna,
        boolean taigaMesaWastelands
    ) {
        // Legacy evaluates the x3 return while iterating biome names; a
        // chunk containing both a WOODS/SWAMP name and anything else
        // still hits the x3 return (the loop checks every name before
        // falling through). The sticky lower groups only matter when no
        // WOODS/SWAMP name exists.
        if (woodsOrSwamp) {
            return 3;
        }
        if (riverPlainsSavanna) {
            return 2;
        }
        if (taigaMesaWastelands) {
            return 1;
        }
        return 0;
    }

    private OverworldSurfacePlants() {
    }
}
