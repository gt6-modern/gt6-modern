// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 10 (D097): the four legacy ground-log registrations
 * (Loader_Worldgen.java L603-L606) in legacy order.
 *
 * <p>Each is a {@code WorldgenOnSurface} pass: {@code amount} target
 * columns per chunk, each rolled at {@code 1/probability}, sky-ray down to
 * the first opaque block and place the log formation described in
 * {@link GroundLogShape} (dry/rotten/mossy/frozen variants, each with the
 * three nextInt(3) axis cases of the legacy sources).</p>
 */
public final class OverworldGroundLogs {
    /** The four ground-log variants. */
    public enum Variant {
        /**
         * Loader_Worldgen.java L603 (1, 8); WorldgenLogDry L54-L56
         * (PLAINS/WOODS/SAVANNA/DESERT/MESA/WASTELANDS biomes; grass, dirt,
         * farmland or sand contact; dry logs BlocksGT.Log1 meta 0).
         */
        DRY("log.dry", 1, 8, NamespacedId.parse("gt6modern:log_dry")),
        /**
         * Loader_Worldgen.java L604 (1, 3); WorldgenLogRotten L54-L56
         * (SWAMP/JUNGLE biomes; water surface or greens contact; rotten
         * logs meta 1).
         */
        ROTTEN("log.rotten", 1, 3, NamespacedId.parse("gt6modern:log_rotten")),
        /**
         * Loader_Worldgen.java L605 (1, 8); WorldgenLogMossy L54-L56
         * (PLAINS/WOODS/SWAMP biomes; grass, dirt or sand contact; mossy
         * logs meta 2, mushrooms on the horizontal cases).
         */
        MOSSY("log.mossy", 1, 8, NamespacedId.parse("gt6modern:log_mossy")),
        /**
         * Loader_Worldgen.java L606 (1, 8); WorldgenLogFrozen L54-L56
         * (FROZEN biomes; grass, dirt, farmland or snow contact with a snow
         * layer above; frozen logs meta 3).
         */
        FROZEN("log.frozen", 1, 8, NamespacedId.parse("gt6modern:log_frozen"));

        private final String registrationName;
        private final int amount;
        private final int probability;
        private final NamespacedId blockId;

        Variant(String registrationName, int amount, int probability, NamespacedId blockId) {
            this.registrationName = registrationName;
            this.amount = amount;
            this.probability = probability;
            this.blockId = blockId;
        }

        /** The legacy registration name. */
        public String registrationName() {
            return registrationName;
        }

        /** The WorldgenOnSurface amount (targets per chunk). */
        public int amount() {
            return amount;
        }

        /** The WorldgenOnSurface probability denominator. */
        public int probability() {
            return probability;
        }

        /** The modern log block of this variant. */
        public NamespacedId blockId() {
            return blockId;
        }
    }

    /** The four variants in legacy registration order (audit lock). */
    public static final List<Variant> VARIANTS =
        List.of(Variant.DRY, Variant.ROTTEN, Variant.MOSSY, Variant.FROZEN);

    private OverworldGroundLogs() {
    }
}
