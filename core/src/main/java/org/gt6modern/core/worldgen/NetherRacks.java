// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G-W-I3b (D102): the Nether surface-rack registration (legacy
 * WorldgenRacks, Loader_Worldgen.java L619, GEN_NETHER).
 *
 * <p>Legacy semantics carried over as pure, deterministic core logic: (1) a
 * per-chunk 50% dice gates the whole pass (legacy aRandom.nextBoolean());
 * (2) checkForMajorWorldgen is the empty-set deferral precedent (D097) - the
 * modern port keeps no major-worldgen registry, so that predicate resolves to
 * false and never adds an extra skip (recorded honestly in D102, following
 * the D097 precedent); (3) one
 * candidate column is drawn per attempt and the first solid, non-liquid,
 * non-air contact above the scanned band carries a 32757-style indicator rack
 * whose payload is chosen by the T120-verbatim 24-branch switch (branches
 * 0-23, plus the legacy default empty rack).
 *
 * <p>The rack is DECORATIVE CONTENT (R6 boundary, D098): it registers no ore
 * block and opens no ore registration lane. A rack carrying an AncientDebris
 * raw-ore/rock payload is NOT a NetherBedrockOre / small-ore registration and
 * therefore does not violate D098's parity-by-absence ruling for
 * ancientdebris.</p>
 */
public final class NetherRacks {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:nether_rocks"
    );

    /** Legacy WorldgenRacks L54 nextBoolean() dice. */
    public static final int CHUNK_DICE_ONE_IN = 2;

    private NetherRacks() {
    }

    /** Contact material classification the 24-branch table keys on. */
    public enum Contact {
        NETHER_BRICK,
        SOUL_SAND,
        GRAVEL,
        OTHER_ROCK
    }

    /**
     * T120-verbatim branch table (legacy WorldgenRacks L65-L90): payload for
     * the drawn branch and the contact classification. Debris/flint sub-branches
     * draw their own 1/4 or gravel check for full determinism.
     */
    public static final class BranchTable {
        private BranchTable() {
        }

        /** Number of switch branches (0-23) in the legacy table. */
        public static final int BRANCH_COUNT = 24;

        public static NetherRackPayload payloadFor(
            int branch,
            Contact contact,
            RollSource random
        ) {
            if (branch < 0 || branch >= BRANCH_COUNT) {
                return NetherRackPayload.EMPTY; // legacy default: none
            }
            return switch (branch) {
                case 0 -> NetherRackPayload.NETHER_QUARTZ_GEM;
                case 1 -> NetherRackPayload.GLOWSTONE_GEM;
                case 2 -> debrisOrRock(random);
                case 3 -> contact == Contact.NETHER_BRICK
                    ? debrisOrRock(random) : NetherRackPayload.NETHER_QUARTZ_GEM;
                case 4 -> contact == Contact.NETHER_BRICK
                    ? debrisOrRock(random) : NetherRackPayload.GLOWSTONE_GEM;
                case 5 -> contact == Contact.NETHER_BRICK
                    ? debrisOrRock(random) : NetherRackPayload.OBSIDIAN_ROCK;
                case 6, 7 -> contact == Contact.SOUL_SAND
                    ? NetherRackPayload.GLOOMSTONE_GEM : NetherRackPayload.FLINT;
                case 8, 9, 10, 11 -> contact == Contact.SOUL_SAND
                    ? NetherRackPayload.NETHER_QUARTZ_GEM : NetherRackPayload.FLINT;
                case 12 -> NetherRackPayload.OBSIDIAN_ROCK;
                case 13, 14, 15 -> NetherRackPayload.BASALT_ROCK;
                case 16, 17, 18, 19, 20, 21, 22, 23 -> contact == Contact.GRAVEL
                    ? NetherRackPayload.FLINT : NetherRackPayload.BLACKSTONE_ROCK;
                default -> NetherRackPayload.EMPTY;
            };
        }

        /** Legacy nextInt(4)==0 ? oreRaw : rockGt debris sub-branch. */
        private static NetherRackPayload debrisOrRock(RollSource random) {
            return random.nextInt(4) == 0
                ? NetherRackPayload.ANCIENT_DEBRIS_RAW_ORE
                : NetherRackPayload.ANCIENT_DEBRIS_ROCK;
        }
    }

    /** Deterministic per-chunk roll source (mirrors Random#nextInt). */
    @FunctionalInterface
    public interface RollSource {
        int nextInt(int bound);
    }
}
