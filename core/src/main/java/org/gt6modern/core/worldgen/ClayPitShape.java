// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

/** Exact 48x48 horizontal mask from the pinned legacy WorldgenPit. */
public final class ClayPitShape {
    public static final int SIZE = 48;
    private static final int[] LEFT_MARGINS = {
        16, 12, 8, 6, 4, 4, 3, 3, 2, 2, 2, 2, 1, 1, 1, 1,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 4, 4, 6, 8, 12, 16
    };

    private ClayPitShape() {
    }

    public static boolean contains(int localX, int localZ) {
        if (localX < 0 || localX >= SIZE || localZ < 0 || localZ >= SIZE) {
            return false;
        }
        int margin = LEFT_MARGINS[localX];
        return localZ >= margin && localZ < SIZE - margin;
    }

    public static int columnCount() {
        int columns = 0;
        for (int localX = 0; localX < SIZE; localX++) {
            for (int localZ = 0; localZ < SIZE; localZ++) {
                if (contains(localX, localZ)) {
                    columns++;
                }
            }
        }
        return columns;
    }
}
