// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 10 (D097): the nine legacy Overworld tree registrations
 * (Loader_Worldgen.java L607-L615) in legacy order.
 *
 * <p>Each is a {@code WorldgenOnSurface} pass that grows the matching
 * sapling meta of {@code BlocksGT.Saplings_AB} (AB: rubber 0, maple 1,
 * willow 2, bluemahoe 3, hazel 4, cinnamon 5, coconut 6, rainbowood 7) or
 * {@code BlocksGT.Saplings_CD} (bluespruce 0) at the sky-ray contact - the
 * worldgen tree equals the sapling's {@code grow} shape (BlockTreeSapling
 * AB/CD.java), ported into {@link TreeShapePlanner}.</p>
 */
public final class OverworldTrees {
    /** The nine tree species, legacy registration order. */
    public enum Species {
        /** L607 (1, 5), BIOMES_RUBBER (taiga family), LogA meta 0. */
        RUBBER(
            "tree.rubber", 1, 5, DecorBiomeGroup.TAIGA,
            "gt6modern:rubber_log", "gt6modern:rubber_leaves",
            "gt6modern:rubber_sapling"
        ),
        /** L608 (1, 5), BIOMES_MAPLE, LogA meta 1. */
        MAPLE(
            "tree.maple", 1, 5, DecorBiomeGroup.MAPLE_FOREST,
            "gt6modern:maple_log", "gt6modern:maple_leaves",
            "gt6modern:maple_sapling"
        ),
        /** L609 (1, 4), BIOMES_WILLOW (= swamp family), LogA meta 2. */
        WILLOW(
            "tree.willow", 1, 4, DecorBiomeGroup.SWAMP,
            "gt6modern:willow_log", "gt6modern:willow_leaves",
            "gt6modern:willow_sapling"
        ),
        /** L610 (1, 3), BIOMES_BLUEMAHOE (= jungle family), LogA meta 3. */
        BLUEMAHOE(
            "tree.bluemahoe", 1, 3, DecorBiomeGroup.JUNGLE,
            "gt6modern:bluemahoe_log", "gt6modern:bluemahoe_leaves",
            "gt6modern:bluemahoe_sapling"
        ),
        /** L611 (1,32), BIOMES_HAZEL (= plains family), LogB meta 0. */
        HAZEL(
            "tree.hazel", 1, 32, DecorBiomeGroup.PLAINS,
            "gt6modern:hazel_log", "gt6modern:hazel_leaves",
            "gt6modern:hazel_sapling"
        ),
        /** L612 (1, 3), BIOMES_CINNAMON (= jungle family), LogB meta 1. */
        CINNAMON(
            "tree.cinnamon", 1, 3, DecorBiomeGroup.JUNGLE,
            "gt6modern:cinnamon_log", "gt6modern:cinnamon_leaves",
            "gt6modern:cinnamon_sapling"
        ),
        /**
         * L613 (1, 1), BIOMES_COCONUT (beach) with the runtime exclusion
         * ladder (mountains/frozen/taiga/swamp/woods, Coconut L57-L62),
         * LogB meta 2.
         */
        COCONUT(
            "tree.coconut", 1, 1, DecorBiomeGroup.BEACH,
            "gt6modern:coconut_log", "gt6modern:coconut_leaves",
            "gt6modern:coconut_sapling"
        ),
        /**
         * L614 (1, 4), BIOMES_RAINBOWOOD (Thaumcraft "Enchanted Forest"
         * only - no modern member, D097) plus the 1/8192 fallback roll
         * (Rainbowood L57).
         */
        RAINBOWOOD(
            "tree.rainbowood", 1, 4, DecorBiomeGroup.RAINBOWOOD,
            "gt6modern:rainbowood_log", "gt6modern:rainbowood_leaves",
            "gt6modern:rainbowood_sapling"
        ),
        /** L615 (1,32), BIOMES_BLUESPRUCE (= mountains family), LogC meta 0. */
        BLUESPRUCE(
            "tree.bluespruce", 1, 32, DecorBiomeGroup.MOUNTAINS,
            "gt6modern:bluespruce_log", "gt6modern:bluespruce_leaves",
            "gt6modern:bluespruce_sapling"
        );

        private final String registrationName;
        private final int amount;
        private final int probability;
        private final DecorBiomeGroup biomeGroup;
        private final NamespacedId logBlock;
        private final NamespacedId leavesBlock;
        private final NamespacedId saplingBlock;

        Species(
            String registrationName, int amount, int probability,
            DecorBiomeGroup biomeGroup, String logBlock, String leavesBlock,
            String saplingBlock
        ) {
            this.registrationName = registrationName;
            this.amount = amount;
            this.probability = probability;
            this.biomeGroup = biomeGroup;
            this.logBlock = NamespacedId.parse(logBlock);
            this.leavesBlock = NamespacedId.parse(leavesBlock);
            this.saplingBlock = NamespacedId.parse(saplingBlock);
        }

        /** The legacy registration name. */
        public String registrationName() {
            return registrationName;
        }

        /** The WorldgenOnSurface amount. */
        public int amount() {
            return amount;
        }

        /** The WorldgenOnSurface probability denominator. */
        public int probability() {
            return probability;
        }

        /** The biome tag gate. */
        public DecorBiomeGroup biomeGroup() {
            return biomeGroup;
        }

        /** The modern log block. */
        public NamespacedId logBlock() {
            return logBlock;
        }

        /** The modern leaves block. */
        public NamespacedId leavesBlock() {
            return leavesBlock;
        }

        /** The dedicated modern sapling block for this legacy meta identity. */
        public NamespacedId saplingBlock() {
            return saplingBlock;
        }
    }

    /** The nine species in legacy registration order (audit lock). */
    public static final List<Species> SPECIES = List.of(Species.values());

    private OverworldTrees() {
    }
}
