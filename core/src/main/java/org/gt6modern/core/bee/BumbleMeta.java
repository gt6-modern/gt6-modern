// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

/**
 * Pure meta arithmetic for bumblebee item variants.
 *
 * <p>Behavioral port of {@code gregtech.items.MultiItemBumbles} meta handling (pinned
 * legacy {@code 3703e403}): {@code meta = speciesId * 10 + variant}, where the variant
 * digit encodes the caste and the scanned bit:</p>
 *
 * <ul>
 *   <li>0 drone, 1 princess, 2 queen, 4 dead; +5 marks the scanned counterpart.</li>
 * </ul>
 */
public final class BumbleMeta {
    public static final int DRONE = 0;
    public static final int PRINCESS = 1;
    public static final int QUEEN = 2;
    public static final int DEAD = 4;
    public static final int SCANNED_BIT = 5;

    /**
     * Catalog species id scale: the catalog ids are the legacy base metas
     * ({@code legacySpeciesNumber * 10}, e.g. species 101 = "Industrial" is
     * catalog id 1010), while {@link #species(int)} answers the bare legacy
     * species number. Multiply this way when converting breeding-table output
     * back into a {@link BumbleSpeciesCatalog} id.
     */
    public static final int SPECIES_ID_SCALE = 10;

    private BumbleMeta() {
    }

    /** {@code meta / 10}: the species identity. */
    public static int species(int meta) {
        return meta / 10;
    }

    /** {@code meta % 10}: caste plus scanned bit. */
    public static int variant(int meta) {
        return meta % 10;
    }

    /** Legacy {@code (meta / 10) % 10}: the species tier (0..3 for the progressive chains). */
    public static int tier(int meta) {
        return (meta / 10) % 10;
    }

    /** Legacy product family {@code meta / 100}. */
    public static int family(int meta) {
        return meta / 100;
    }

    /** Legacy {@code bumbleType(meta) % 5}: 0 drone, 1 princess, 2 queen, 4 dead. */
    public static int caste(int meta) {
        return variant(meta) % 5;
    }

    public static boolean isScanned(int meta) {
        return variant(meta) >= SCANNED_BIT;
    }

    /** Legacy {@code bumbleScan}: unscanned gains the scanned bit, scanned stays. */
    public static int scan(int meta) {
        return variant(meta) < SCANNED_BIT ? meta + SCANNED_BIT : meta;
    }

    /** Legacy {@code bumbleKill}: anything becomes the dead caste of its species, keeping the scanned bit. */
    public static int kill(int meta) {
        return variant(meta) % 5 != 4 ? (meta / 5) * 5 + 4 : meta;
    }

    /** Legacy {@code bumbleCrown}: becomes the queen caste of its species, keeping the scanned bit. */
    public static int crown(int meta) {
        return variant(meta) % 5 != 2 ? (meta / 5) * 5 + 2 : meta;
    }

    private static int casteOf(int meta, int caste, int scannedOffset) {
        return species(meta) * 10 + caste + scannedOffset;
    }

    public static int drone(int meta) {
        return casteOf(meta, DRONE, 0);
    }

    public static int princess(int meta) {
        return casteOf(meta, PRINCESS, 0);
    }

    public static int queen(int meta) {
        return casteOf(meta, QUEEN, 0);
    }

    public static int dead(int meta) {
        return casteOf(meta, DEAD, 0);
    }

    public static int scannedDrone(int meta) {
        return casteOf(meta, DRONE, SCANNED_BIT);
    }

    public static int scannedPrincess(int meta) {
        return casteOf(meta, PRINCESS, SCANNED_BIT);
    }

    public static int scannedQueen(int meta) {
        return casteOf(meta, QUEEN, SCANNED_BIT);
    }

    public static int scannedDead(int meta) {
        return casteOf(meta, DEAD, SCANNED_BIT);
    }

    /** Legacy {@code bumbleEqual}: same species regardless of caste or scanned bit. */
    public static boolean sameSpecies(int metaA, int metaB) {
        return species(metaA) == species(metaB);
    }
}
