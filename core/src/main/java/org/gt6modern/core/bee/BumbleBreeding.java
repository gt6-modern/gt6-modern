// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.random.RandomGenerator;

/**
 * Pure breeding tables: mutation, product chances and the cross-species combine matrix.
 *
 * <p>Behavioral port of {@code gregtech.items.MultiItemBumbles} (pinned legacy
 * {@code 3703e403}) {@code bumbleMutateChance}/{@code bumbleMutate}/
 * {@code bumbleProductChance}/{@code bumbleCombine}.</p>
 */
public final class BumbleBreeding {
    private BumbleBreeding() {
    }

    /** Chance in 1/10000 that an offspring mutates, by species tier (legacy {@code bumbleMutateChance}). */
    public static int mutateChance(int meta) {
        return switch (BumbleMeta.tier(meta)) {
            case 0, 1 -> 500;
            case 2 -> 250;
            case 3 -> 25;
            default -> 0;
        };
    }

    /**
     * Random mutation of a same-species offspring (legacy {@code bumbleMutate}):
     * tier 0 climbs one step, tier 3 drops one step, tiers 1/2 move either way.
     */
    public static int mutate(int meta, RandomGenerator random) {
        return switch (BumbleMeta.tier(meta)) {
            case 0 -> meta + 10;
            case 1, 2 -> meta + (random.nextBoolean() ? 10 : -10);
            case 3 -> meta - 10;
            default -> meta;
        };
    }

    /** Chance in 1/10000 for one product roll, by species tier (legacy {@code bumbleProductChance}). */
    public static int productChance(int meta) {
        return switch (BumbleMeta.tier(meta)) {
            case 0 -> 2500;
            case 1 -> 5000;
            case 2 -> 7500;
            default -> 10000;
        };
    }

    /** Legacy {@code bumbleProductCount} is always 1 comb per production roll. */
    public static int productCount(int meta) {
        return 1;
    }

    /**
     * Cross-species combination (legacy {@code bumbleCombine} GT6 breeding cases).
     *
     * @param metaA princess-side meta
     * @param metaB drone-side meta
     * @param caste legacy {@code aBumbleType}: 0 for drones, 1 for princesses
     * @return the offspring meta base (catalog base meta + caste), or the
     *         princess species fallback when no special combination applies;
     *         all special-case results are catalog base metas
     *         (BumbleMeta.SPECIES_ID_SCALE x the legacy switch values)
     */
    public static int combine(int metaA, int metaB, int caste) {
        int a = BumbleMeta.species(metaA);
        int b = BumbleMeta.species(metaB);
        return switch (a) {
            case 3 -> switch (b) {
                case 13 -> offspring(10100, caste);
                case 53 -> offspring(10000, caste);
                case 93 -> offspring(10200, caste);
                default -> fallback(metaA, caste);
            };
            case 13 -> switch (b) {
                case 3 -> offspring(10100, caste);
                case 53 -> offspring(10400, caste);
                default -> fallback(metaA, caste);
            };
            case 33 -> switch (b) {
                case 43 -> offspring(10300, caste);
                case 1053 -> offspring(20000, caste);
                default -> fallback(metaA, caste);
            };
            case 43 -> switch (b) {
                case 33 -> offspring(10300, caste);
                case 1053 -> offspring(20200, caste);
                default -> fallback(metaA, caste);
            };
            case 53 -> switch (b) {
                case 3 -> offspring(10000, caste);
                case 13 -> offspring(10400, caste);
                case 1053 -> offspring(20300, caste);
                default -> fallback(metaA, caste);
            };
            case 63 -> switch (b) {
                case 93 -> offspring(10500, caste);
                default -> fallback(metaA, caste);
            };
            case 73 -> switch (b) {
                case 1053 -> offspring(20100, caste);
                default -> fallback(metaA, caste);
            };
            case 93 -> switch (b) {
                case 3 -> offspring(10200, caste);
                case 63 -> offspring(10500, caste);
                default -> fallback(metaA, caste);
            };
            case 1053 -> switch (b) {
                case 33 -> offspring(20000, caste);
                case 43 -> offspring(20200, caste);
                case 53 -> offspring(20300, caste);
                case 73 -> offspring(20100, caste);
                default -> fallback(metaA, caste);
            };
            default -> fallback(metaA, caste);
        };
    }

    private static int offspring(int speciesBase, int caste) {
        return speciesBase + caste;
    }

    private static int fallback(int metaA, int caste) {
        return BumbleMeta.species(metaA) * BumbleMeta.SPECIES_ID_SCALE + caste;
    }
}
