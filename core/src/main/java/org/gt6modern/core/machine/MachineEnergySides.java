// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Locale;

/**
 * P12-H02 / ISSUE-178: decoder for the catalog {@code energyAcceptedSides}
 * masks (e.g. {@code SBIT_B}, {@code SBIT_L|SBIT_R}, {@code 63}) and the
 * verbatim port of the legacy facing rotation that turns a catalog-relative
 * side mask into an absolute side check.
 *
 * <p>Table ported verbatim from pinned legacy {@code CS.java}
 * {@code FACING_ROTATIONS}: row = legacy facing index
 * (0=down, 1=up, 2=north, 3=south, 4=west, 5=east — the same ordinal order as
 * modern {@code Direction}), column = absolute side ordinal, value = the
 * relative orientation (0=bottom, 1=top, 2=left, 3=front, 4=right, 5=back)
 * whose SBIT bit is tested against the catalog mask
 * ({@code SBIT_D=1, SBIT_U=2, SBIT_L=4, SBIT_F=8, SBIT_R=16, SBIT_B=32}).</p>
 */
public final class MachineEnergySides {
    /** -1 means the catalog row declares no mask: every side is allowed. */
    public static final int ALL_SIDES = -1;

    private static final int[][] FACING_ROTATIONS = {
        {0, 1, 2, 3, 4, 5},
        {0, 1, 2, 3, 4, 5},
        {0, 1, 3, 5, 4, 2},
        {0, 1, 5, 3, 2, 4},
        {0, 1, 2, 4, 3, 5},
        {0, 1, 4, 2, 5, 3}
    };

    private MachineEnergySides() {
    }

    /** Parses the catalog mask; {@link #ALL_SIDES} when the row declares none. */
    public static int parseLegacyMask(String catalogSides) {
        if (catalogSides == null || catalogSides.isBlank()) {
            return ALL_SIDES;
        }
        String trimmed = catalogSides.trim();
        if (trimmed.chars().allMatch(ch -> ch >= '0' && ch <= '9')) {
            return Integer.parseInt(trimmed);
        }
        int mask = 0;
        for (String token : trimmed.toUpperCase(Locale.ROOT).split("\\|")) {
            mask |= switch (token.trim()) {
                case "SBIT_D" -> 1;
                case "SBIT_U" -> 2;
                case "SBIT_L", "SBIT_N" -> 4;
                case "SBIT_F", "SBIT_S" -> 8;
                case "SBIT_R", "SBIT_W" -> 16;
                case "SBIT_B", "SBIT_E" -> 32;
                case "SBIT_A", "SBIT_I" -> 64;
                default -> throw new IllegalArgumentException(
                    "Unknown SBIT token in catalog mask: " + token
                );
            };
        }
        return mask;
    }

    /**
     * Whether the machine accepts energy on {@code sideOrdinal} (modern
     * {@code Direction} ordinal) given the catalog mask and the legacy facing
     * index (same ordinal order as modern {@code Direction}).
     */
    public static boolean sideAllowed(int mask, int facingIndex, int sideOrdinal) {
        if (mask == ALL_SIDES) {
            return true;
        }
        int relativeSide = FACING_ROTATIONS[facingIndex][sideOrdinal];
        return (mask & (1 << relativeSide)) != 0;
    }
}
