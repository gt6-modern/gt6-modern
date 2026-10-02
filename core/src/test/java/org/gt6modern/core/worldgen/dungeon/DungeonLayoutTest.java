// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Legacy-fidelity tests for the DungeonGT layout generation
 * (gregapi/worldgen/dungeon/WorldgenDungeonGT.java L137-295).
 */
public class DungeonLayoutTest {
    private static final class FixedRandom extends java.util.Random {
        private final long[] values;
        private int index;
        FixedRandom(long... values) { this.values = values; }
        @Override public int nextInt(int bound) {
            if (bound <= 0) throw new IllegalArgumentException("bound must be positive");
            return (int) (values[index++ % values.length] % bound);
        }
    }

    @Test
    public void dimensionsMatchLegacyFormula() {
        // legacy L159: 2 + mMinSize + nextInt(1 + mMaxSize - mMinSize), per axis
        for (int trial = 0; trial < 50; trial++) {
            byte[][] layout = DungeonLayout.generate(new java.util.Random(trial), 3, 7, 6);
            assertTrue(layout.length >= 2 + 3 && layout.length <= 2 + 7,
                "x size in [min+2, max+2]: " + layout.length);
            assertTrue(layout[0].length >= 2 + 3 && layout[0].length <= 2 + 7,
                "z size in [min+2, max+2]: " + layout[0].length);
        }
    }

    @Test
    public void exactlyOneBarracksAndOneEntrance() {
        // legacy L180-184: k starts at -1 and decrements per important room;
        // IMPORTANT_ROOM_COUNT = 2 -> one -1 (Barracks) and one -2 (Entrance).
        for (int trial = 0; trial < 50; trial++) {
            byte[][] layout = DungeonLayout.generate(new java.util.Random(trial), 3, 7, 6);
            int barracks = 0, entrance = 0;
            for (byte[] row : layout) for (byte cell : row) {
                if (cell == DungeonLayout.BARRACKS) barracks++;
                if (cell == DungeonLayout.ENTRANCE) entrance++;
            }
            assertEquals(1, barracks, "exactly one barracks");
            assertEquals(1, entrance, "exactly one entrance");
        }
    }

    @Test
    public void importantRoomsAreInInterior() {
        // legacy L181-182: 1 + nextInt(length - 2) -> interior only.
        for (int trial = 0; trial < 50; trial++) {
            byte[][] layout = DungeonLayout.generate(new java.util.Random(trial), 3, 7, 6);
            for (int i = 0; i < layout.length; i++) {
                for (int j = 0; j < layout[i].length; j++) {
                    if (layout[i][j] == DungeonLayout.BARRACKS
                        || layout[i][j] == DungeonLayout.ENTRANCE) {
                        assertTrue(i >= 1 && i <= layout.length - 2, "interior x: " + i);
                        assertTrue(j >= 1 && j <= layout[i].length - 2, "interior z: " + j);
                    }
                }
            }
        }
    }

    @Test
    public void atLeastTwoGenericRooms() {
        // legacy L187: the placement loop runs while tRoomCount < 2.
        for (int trial = 0; trial < 50; trial++) {
            byte[][] layout = DungeonLayout.generate(new java.util.Random(trial), 3, 7, 6);
            int rooms = 0;
            for (byte[] row : layout) for (byte cell : row) if (cell > 0) rooms++;
            assertTrue(rooms >= 2, "at least two generic rooms, got " + rooms);
        }
    }

    @Test
    public void roomsConnectToTheCorridorNetwork() {
        // legacy L189-193: every placed room gets a corridor line to the
        // layout centre; after pruning every non-zero cell must therefore be
        // connected (flood fill from the barracks must reach all of them).
        for (int trial = 0; trial < 50; trial++) {
            byte[][] layout = DungeonLayout.generate(new java.util.Random(trial), 3, 7, 6);
            int total = 0;
            int bi = -1, bj = -1;
            for (int i = 0; i < layout.length; i++) {
                for (int j = 0; j < layout[i].length; j++) {
                    if (layout[i][j] != 0) total++;
                    if (layout[i][j] == DungeonLayout.BARRACKS) { bi = i; bj = j; }
                }
            }
            boolean[] visited = new boolean[layout.length * layout[0].length];
            floodFill(layout, visited, bi, bj);
            int reached = 0;
            for (int i = 0; i < layout.length; i++) {
                for (int j = 0; j < layout[i].length; j++) {
                    if (visited[i * layout[i].length + j]) reached++;
                }
            }
            assertEquals(total, reached, "all non-zero cells must be connected");
        }
    }

    @Test
    public void prunedCorridorsHaveAtLeastTwoConnections() {
        // legacy L209: corridors with <= 1 connection are removed.
        for (int trial = 0; trial < 50; trial++) {
            byte[][] layout = DungeonLayout.generate(new java.util.Random(trial), 3, 7, 6);
            for (int i = 1; i < layout.length - 1; i++) {
                for (int j = 1; j < layout[i].length - 1; j++) {
                    if (layout[i][j] == DungeonLayout.CORRIDOR) {
                        int connections = 0;
                        if (layout[i + 1][j] != 0) connections++;
                        if (layout[i - 1][j] != 0) connections++;
                        if (layout[i][j + 1] != 0) connections++;
                        if (layout[i][j - 1] != 0) connections++;
                        assertTrue(connections >= 2,
                            "corridor at " + i + "," + j + " has " + connections);
                    }
                }
            }
        }
    }

    @Test
    public void keyIdsAreSequentialDescending() {
        // legacy L170-171: ids[0] = 1 + max(rand, nanoTime), then ids[i] = ids[i-1] - 1.
        long[] ids = DungeonKeyPlan.generateKeyIds(987654321L);
        assertEquals(5, ids.length);
        assertEquals(987654321L, ids[0]);
        for (int i = 1; i < ids.length; i++) {
            assertEquals(ids[i - 1] - 1, ids[i], "descending consecutive key ids");
        }
    }

    @Test
    public void keyIdsAreNeverZeroOrNegative() {
        // firstKeyId() is 1 + max(nextInt(1000000), nanoTime) >= 2, so the
        // five-key descending run never underflows (legacy has no clamp; the
        // first id's magnitude IS the guarantee).
        long[] ids = DungeonKeyPlan.generateKeyIds(
            DungeonKeyPlan.firstKeyId(new FixedRandom(999999), 1L));
        for (long id : ids) assertTrue(id > 0, "key id must be positive");
    }

    @Test
    public void cheapKeyMaterialsMatchLegacySet() {
        // legacy IL.java L518: KEYS_CHEAP = {Brass, Bronze, Iron, Lead, Tin}
        assertEquals(java.util.List.of("brass", "bronze", "iron", "lead", "tin"),
            DungeonKeyPlan.KEY_MATERIALS);
    }

    @Test
    public void keySlotAssignmentIsBiasedTo28Slots() {
        // legacy L115: tKeySlot = next(28) - the shelf has 2x14 slots.
        assertEquals(28, DungeonKeyPlan.SHELF_SLOT_COUNT);
        int slot = DungeonKeyPlan.assignKeySlot(new FixedRandom(27));
        assertEquals(27, slot);
        slot = DungeonKeyPlan.assignKeySlot(new FixedRandom(28));
        assertEquals(0, slot, "28 wraps to slot 0");
    }

    @Test
    public void keyItemOrderMatchesLegacy() {
        // legacy L173: Key #(i+1) for the i-th key stack.
        for (int i = 0; i < 5; i++) {
            assertEquals("Key #" + (i + 1), DungeonKeyPlan.keyDisplayName(i));
        }
    }

    private static void floodFill(byte[][] layout, boolean[] visited, int i, int j) {
        if (i < 0 || j < 0 || i >= layout.length || j >= layout[0].length) return;
        int index = i * layout[i].length + j;
        if (visited[index] || layout[i][j] == 0) return;
        visited[index] = true;
        floodFill(layout, visited, i + 1, j);
        floodFill(layout, visited, i - 1, j);
        floodFill(layout, visited, i, j + 1);
        floodFill(layout, visited, i, j - 1);
    }
}
