// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.dungeon;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Legacy-fidelity DungeonGT layout generation, ported from
 * {@code gregapi/worldgen/dungeon/WorldgenDungeonGT.java} (L137-295).
 *
 * <p>The layout is a {@code byte[sizeX][sizeZ]} grid over 16x16 chunk cells:
 * <ul>
 *   <li>{@code 0} — wall / solid (not carved)</li>
 *   <li>{@code 1} — generic room slot (positive = room id)</li>
 *   <li>{@code -1} — the Barracks (first important room)</li>
 *   <li>{@code -2} — the Entrance (second important room)</li>
 *   <li>{@code -128} — corridor spine</li>
 * </ul>
 */
public final class DungeonLayout {
    /** legacy ROOM_ID_COUNT. */
    public static final int ROOM_ID_COUNT = 1;
    /** legacy IMPORTANT_ROOM_COUNT: the Barracks (-1) and the Entrance (-2). */
    public static final int IMPORTANT_ROOM_COUNT = 2;

    public static final byte ROOM = 1;
    public static final byte BARRACKS = -1;
    public static final byte ENTRANCE = -2;
    public static final byte CORRIDOR = -128;

    private DungeonLayout() {}

    /**
     * The full legacy layout pipeline: random size, two important rooms, the
     * room-chance scatter, corridor lines to the centre, and the two pruning
     * passes.
     */
    public static byte[][] generate(RandomGenerator random, int minSize, int maxSize, int roomChance) {
        int minX = Math.max(2, minSize);
        int maxX = Math.max(minX, maxSize);
        byte[][] layout = new byte[2 + minX + random.nextInt(1 + maxX - minX)]
            [2 + minX + random.nextInt(1 + maxX - minX)];

        // legacy L180-184: place the two important rooms (k = -1, -2).
        for (int k = -1, l = 0; k >= -IMPORTANT_ROOM_COUNT && l < 10000; l++) {
            int i = 1 + random.nextInt(layout.length - 2);
            int j = 1 + random.nextInt(layout[i].length - 2);
            if (layout[i][j] == 0) layout[i][j] = (byte) k--;
        }

        // legacy L186-187: scatter generic rooms until at least two exist.
        int roomCount = 0;
        while (roomCount < 2) {
            for (int i = 1; i < layout.length - 1; i++) {
                for (int j = 1; j < layout[i].length - 1; j++) {
                    if (layout[i][j] == 0 && random.nextInt(roomChance) == 0) {
                        layout[i][j] = (byte) (1 + random.nextInt(ROOM_ID_COUNT));
                        roomCount++;
                    }
                }
            }
        }

        // legacy L189-193: carve a corridor line from every room to the centre.
        for (int i = 1; i < layout.length - 1; i++) {
            for (int j = 1; j < layout[i].length - 1; j++) {
                if (layout[i][j] != 0) {
                    int a = i, b = j;
                    while (a != layout.length / 2) {
                        a += (a > (layout.length / 2) ? -1 : +1);
                        if (layout[a][b] == 0) layout[a][b] = CORRIDOR; else break;
                    }
                    while (b != layout[a].length / 2) {
                        b += (b > (layout[a].length / 2) ? -1 : +1);
                        if (layout[a][b] == 0) layout[a][b] = CORRIDOR; else break;
                    }
                }
            }
        }

        prune(layout, false);
        prune(layout, true);
        return layout;
    }

    /**
     * legacy L198-248: iteratively remove corridors with at most one
     * connection or the corner/第五-connection dead patterns. The second pass
     * adds the diagonal-connection counting (L229-241).
     */
    private static void prune(byte[][] layout, boolean diagonal) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int i = 1; i < layout.length - 1; i++) {
                for (int j = 1; j < layout[i].length - 1; j++) {
                    if (layout[i][j] != CORRIDOR) continue;

                    // straight passages are never pruned (legacy L203-204, L221-222)
                    if (layout[i + 1][j] != 0 && layout[i - 1][j] != 0
                        && layout[i][j - 1] == 0 && layout[i][j + 1] == 0) continue;
                    if (layout[i + 1][j] == 0 && layout[i - 1][j] == 0
                        && layout[i][j - 1] != 0 && layout[i][j + 1] != 0) continue;

                    int connections = 0;
                    if (layout[i + 1][j] != 0) connections++;
                    if (layout[i - 1][j] != 0) connections++;
                    if (layout[i][j + 1] != 0) connections++;
                    if (layout[i][j - 1] != 0) connections++;

                    if (connections <= 1) {
                        layout[i][j] = 0;
                        changed = true;
                        continue;
                    }

                    if (diagonal) {
                        if (layout[i + 1][j + 1] != 0) connections++;
                        if (layout[i + 1][j - 1] != 0) connections++;
                        if (layout[i - 1][j + 1] != 0) connections++;
                        if (layout[i - 1][j - 1] != 0) connections++;

                        if (connections >= 7) {
                            layout[i][j] = 0;
                            changed = true;
                            continue;
                        }

                        if (connections == 5) {
                            if (layout[i + 1][j - 1] == 0 && layout[i + 1][j] == 0 && layout[i + 1][j + 1] == 0) {
                                layout[i][j] = 0; changed = true; continue;
                            }
                            if (layout[i - 1][j - 1] == 0 && layout[i - 1][j] == 0 && layout[i - 1][j + 1] == 0) {
                                layout[i][j] = 0; changed = true; continue;
                            }
                            if (layout[i - 1][j + 1] == 0 && layout[i][j + 1] == 0 && layout[i + 1][j + 1] == 0) {
                                layout[i][j] = 0; changed = true; continue;
                            }
                            if (layout[i - 1][j - 1] == 0 && layout[i][j - 1] == 0 && layout[i + 1][j - 1] == 0) {
                                layout[i][j] = 0; changed = true; continue;
                            }
                        }
                    }

                    // corner-hole patterns (legacy L211-214, L243-246)
                    if (layout[i + 1][j] != 0 && layout[i + 1][j + 1] != 0 && layout[i][j + 1] != 0
                        && layout[i - 1][j] == 0 && layout[i][j - 1] == 0) {
                        layout[i][j] = 0; changed = true; continue;
                    }
                    if (layout[i + 1][j] != 0 && layout[i + 1][j - 1] != 0 && layout[i][j - 1] != 0
                        && layout[i - 1][j] == 0 && layout[i][j + 1] == 0) {
                        layout[i][j] = 0; changed = true; continue;
                    }
                    if (layout[i - 1][j] != 0 && layout[i - 1][j + 1] != 0 && layout[i][j + 1] != 0
                        && layout[i + 1][j] == 0 && layout[i][j - 1] == 0) {
                        layout[i][j] = 0; changed = true; continue;
                    }
                    if (layout[i - 1][j] != 0 && layout[i - 1][j - 1] != 0 && layout[i][j - 1] != 0
                        && layout[i + 1][j] == 0 && layout[i][j + 1] == 0) {
                        layout[i][j] = 0; changed = true; continue;
                    }
                }
            }
        }
    }

    /** Count the horizontal (4-neighbour) non-zero connections, legacy L206/L253. */
    public static int connectionCount(byte[][] layout, int i, int j) {
        int connections = 0;
        if (i + 1 < layout.length && layout[i + 1][j] != 0) connections++;
        if (i - 1 >= 0 && layout[i - 1][j] != 0) connections++;
        if (j + 1 < layout[i].length && layout[i][j + 1] != 0) connections++;
        if (j - 1 >= 0 && layout[i][j - 1] != 0) connections++;
        return connections;
    }
}
