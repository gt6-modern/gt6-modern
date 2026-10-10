// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.worldgen.dungeon.DungeonRoomCatalog.RoomKind;
import org.junit.jupiter.api.Test;

/**
 * Pure-core regression tests for the B00 anchor-derived dungeon plan.
 *
 * <p>All tests are deterministic and operate on real eligible anchors found by
 * scanning a finite fixed grid with a fixed world seed, so the size-collapse,
 * double-roll and non-determinism failures are actually reachable.</p>
 */
class DungeonGenerationPlanTest {
    private static final long WORLD_SEED = 602214076000L;
    private static final int ROOM_WINDOW = 4;
    private static final int SCAN_RADIUS = 1100;
    private static final int SAMPLE_SIZE = 64;

    /** Source expression from WorldgenDungeonGT.
     * @param chunkX chunk x
     * @param chunkZ chunk z
     * @return true if the chunk passes the geometric anchor predicate
     */
    private static boolean sourceAnchorEligible(int chunkX, int chunkZ) {
        if (Math.abs((long) chunkX) % 11 != 5) return false;
        if (Math.abs((long) chunkZ) % 11 != 5) return false;
        long blockX = (long) chunkX * 16;
        long blockZ = (long) chunkZ * 16;
        return !(Math.abs(blockX) < 256 + 7 * 16 && Math.abs(blockZ) < 256 + 7 * 16);
    }

    @Test
    void explicitGridEligibilityMatchesSourceExpression() {
        assertTrue(DungeonGenerationPlan.isAnchorChunk(27, 5));
        assertTrue(DungeonGenerationPlan.isAnchorChunk(5, -27));
        assertTrue(DungeonGenerationPlan.isAnchorChunk(-27, -5));
        assertFalse(DungeonGenerationPlan.isAnchorChunk(16, 16));
        assertFalse(DungeonGenerationPlan.isAnchorChunk(5, 5));
        assertFalse(DungeonGenerationPlan.isAnchorChunk(6, 6));

        for (int x = -256; x <= 256; x++) {
            for (int z = -256; z <= 256; z++) {
                assertEquals(sourceAnchorEligible(x, z), DungeonGenerationPlan.isAnchorChunk(x, z),
                    "eligibility mismatch at " + x + "," + z);
            }
        }
    }

    @Test
    void extremeCoordinatesDoNotOverflow() {
        // Must not throw and must agree with the long-cast source expression.
        assertEquals(sourceAnchorEligible(Integer.MIN_VALUE, Integer.MIN_VALUE),
            DungeonGenerationPlan.isAnchorChunk(Integer.MIN_VALUE, Integer.MIN_VALUE));
        assertEquals(sourceAnchorEligible(Integer.MAX_VALUE, Integer.MAX_VALUE),
            DungeonGenerationPlan.isAnchorChunk(Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertEquals(sourceAnchorEligible(Integer.MIN_VALUE, Integer.MAX_VALUE),
            DungeonGenerationPlan.isAnchorChunk(Integer.MIN_VALUE, Integer.MAX_VALUE));
        assertEquals(sourceAnchorEligible(Integer.MAX_VALUE, Integer.MIN_VALUE),
            DungeonGenerationPlan.isAnchorChunk(Integer.MAX_VALUE, Integer.MIN_VALUE));
        assertEquals(sourceAnchorEligible(5, Integer.MIN_VALUE),
            DungeonGenerationPlan.isAnchorChunk(5, Integer.MIN_VALUE));
        assertEquals(sourceAnchorEligible(Integer.MIN_VALUE, 5),
            DungeonGenerationPlan.isAnchorChunk(Integer.MIN_VALUE, 5));
    }

    @Test
    void acceptedAnchorsAreDeterministicAcrossReconstructionAndQueryOrder() {
        List<long[]> anchors = acceptedAnchors(1);
        long[] anchor = anchors.get(0);
        int ax = (int) anchor[0];
        int az = (int) anchor[1];

        DungeonGenerationPlan first = DungeonGenerationPlan.build(WORLD_SEED, ax, az);
        DungeonGenerationPlan second = DungeonGenerationPlan.build(WORLD_SEED, ax, az);
        assertEquals(first.color(), second.color());
        assertEquals(first.sizeX(), second.sizeX());
        assertEquals(first.sizeZ(), second.sizeZ());

        for (int dx = -ROOM_WINDOW; dx <= ROOM_WINDOW; dx++) {
            for (int dz = -ROOM_WINDOW; dz <= ROOM_WINDOW; dz++) {
                DungeonGenerationPlan.Room a = first.roomAt(ax + dx, az + dz);
                DungeonGenerationPlan.Room b = second.roomAt(ax + dx, az + dz);
                assertEquals(a == null, b == null, "occupancy differs at " + dx + "," + dz);
                if (a != null) assertSameRoom(a, b);
            }
        }

        // Random query order must yield the same answers.
        java.util.Random order = new java.util.Random(12345L);
        for (int n = 0; n < 64; n++) {
            int dx = order.nextInt(2 * ROOM_WINDOW + 1) - ROOM_WINDOW;
            int dz = order.nextInt(2 * ROOM_WINDOW + 1) - ROOM_WINDOW;
            DungeonGenerationPlan.Room a = first.roomAt(ax + dx, az + dz);
            DungeonGenerationPlan.Room b = second.roomAt(ax + dx, az + dz);
            assertEquals(a == null, b == null, "query-order occupancy differs at " + dx + "," + dz);
            if (a != null) assertSameRoom(a, b);
        }

        // Reversed ordered offsets must yield the same answers.
        for (int dx = ROOM_WINDOW; dx >= -ROOM_WINDOW; dx--) {
            for (int dz = ROOM_WINDOW; dz >= -ROOM_WINDOW; dz--) {
                DungeonGenerationPlan.Room a = first.roomAt(ax + dx, az + dz);
                DungeonGenerationPlan.Room b = second.roomAt(ax + dx, az + dz);
                assertEquals(a == null, b == null, "reverse-order occupancy differs at " + dx + "," + dz);
                if (a != null) assertSameRoom(a, b);
            }
        }
    }

    @Test
    void roomAtOutsideOrNonOccupiedIsNullAndCellsAreUnique() {
        List<long[]> anchors = acceptedAnchors(1);
        long[] anchor = anchors.get(0);
        int ax = (int) anchor[0];
        int az = (int) anchor[1];
        DungeonGenerationPlan plan = DungeonGenerationPlan.build(WORLD_SEED, ax, az);

        assertNull(plan.roomAt(ax - 50, az));
        assertNull(plan.roomAt(ax, az + 50));
        assertNull(plan.roomAt(ax - 50, az + 50));

        Map<String, DungeonGenerationPlan.Room> seen = new HashMap<>();
        int occupied = 0;
        for (int dx = -ROOM_WINDOW; dx <= ROOM_WINDOW; dx++) {
            for (int dz = -ROOM_WINDOW; dz <= ROOM_WINDOW; dz++) {
                DungeonGenerationPlan.Room room = plan.roomAt(ax + dx, az + dz);
                if (room == null) continue;
                occupied++;
                assertTrue(Math.abs(dx) <= 3 && Math.abs(dz) <= 3, "room beyond +/-3 at " + dx + "," + dz);
                String cellKey = (ax + dx) + ":" + (az + dz);
                assertNull(seen.put(cellKey, room), "duplicate cell at " + cellKey);
            }
        }
        assertTrue(occupied > 0, "expected at least one occupied cell");
    }

    @Test
    void roomKindCompositionHasOneBarracksEntranceAndAtLeastTwoGenericRooms() {
        List<long[]> anchors = acceptedAnchors(12);
        for (long[] anchor : anchors) {
            int ax = (int) anchor[0];
            int az = (int) anchor[1];
            DungeonGenerationPlan plan = DungeonGenerationPlan.build(WORLD_SEED, ax, az);

            int barracks = 0;
            int entrance = 0;
            int generic = 0;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    DungeonGenerationPlan.Room room = plan.roomAt(ax + dx, az + dz);
                    if (room == null) continue;
                    if (room.cell() == DungeonLayout.BARRACKS) barracks++;
                    if (room.cell() == DungeonLayout.ENTRANCE) entrance++;
                    if (room.positiveRoom()) {
                        assertNotNull(room.kind(), "positive room without kind at " + dx + "," + dz);
                        assertTrue(room.kind() == RoomKind.ROOM_EMPTY
                                || DungeonRoomCatalog.NORMAL_ROOMS.contains(room.kind())
                                || DungeonRoomCatalog.DEAD_END_ROOMS.contains(room.kind()),
                            "room kind outside pools: " + room.kind());
                        int connections = connectionCount(plan, ax, az, room);
                        if (connections == 1) {
                            assertTrue(room.kind() == RoomKind.ROOM_EMPTY
                                    || DungeonRoomCatalog.DEAD_END_ROOMS.contains(room.kind()),
                                "dead-end room not from DEAD_END_ROOMS: " + room.kind());
                        } else {
                            assertTrue(room.kind() == RoomKind.ROOM_EMPTY
                                    || DungeonRoomCatalog.NORMAL_ROOMS.contains(room.kind()),
                                "normal room not from NORMAL_ROOMS: " + room.kind());
                        }
                    }
                    if (room.cell() > 0) {
                        generic++;
                    }
                }
            }
            assertEquals(1, barracks, "barracks count at " + ax + "," + az);
            assertEquals(1, entrance, "entrance count at " + ax + "," + az);
            assertTrue(generic >= 2, "expected >=2 generic rooms at " + ax + "," + az);
        }
    }

    @Test
    void acceptedAnchorsUseFullSizeRangeOnBothAxesAndReachOutermostRing() {
        List<long[]> anchors = acceptedAnchors(SAMPLE_SIZE);

        Set<Integer> sizesX = new HashSet<>();
        Set<Integer> sizesZ = new HashSet<>();
        boolean sawOutermost = false;
        for (long[] anchor : anchors) {
            int ax = (int) anchor[0];
            int az = (int) anchor[1];
            DungeonGenerationPlan plan = DungeonGenerationPlan.build(WORLD_SEED, ax, az);
            int sx = plan.sizeX();
            int sz = plan.sizeZ();
            assertTrue(sx >= 5 && sx <= 9, "sizeX out of range: " + sx);
            assertTrue(sz >= 5 && sz <= 9, "sizeZ out of range: " + sz);
            sizesX.add(sx);
            sizesZ.add(sz);

            int halfX = sx / 2;
            int halfZ = sz / 2;
            DungeonGenerationPlan.Room center = plan.roomAt(ax, az);
            if (center != null) {
                assertEquals(halfX, center.gridI(), "center gridI sizeX relation");
                assertEquals(halfZ, center.gridJ(), "center gridJ sizeZ relation");
            }

            for (int i = 0; i < sx; i++) {
                for (int j = 0; j < sz; j++) {
                    DungeonGenerationPlan.Room room =
                        plan.roomAt(ax + (i - halfX), az + (j - halfZ));
                    if (room == null) continue;
                    int dx = room.gridI() - halfX;
                    int dz = room.gridJ() - halfZ;
                    if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                        sawOutermost = true;
                    }
                }
            }
        }
        assertEquals(Set.of(5, 6, 7, 8, 9), sizesX, "expected every width 5..9 across sample");
        assertEquals(Set.of(5, 6, 7, 8, 9), sizesZ, "expected every depth 5..9 across sample");
        assertTrue(sawOutermost, "expected at least one room at the outermost +-3 offset");
    }

    @Test
    void keyIdsAreOrderedClonedAndUniqueAcrossAnchors() {
        List<long[]> anchors = acceptedAnchors(SAMPLE_SIZE);
        List<long[]> allKeyIds = new ArrayList<>();
        boolean sawAboveOneMillion = false;
        for (long[] anchor : anchors) {
            int ax = (int) anchor[0];
            int az = (int) anchor[1];
            DungeonGenerationPlan plan = DungeonGenerationPlan.build(WORLD_SEED, ax, az);
            long[] ids = plan.keyIds();
            assertEquals(DungeonKeyPlan.KEY_MATERIALS.size(), ids.length, "key id count");
            for (int i = 0; i < ids.length; i++) {
                assertTrue(ids[i] > 0, "non-positive key id: " + ids[i]);
                if (i > 0) assertEquals(ids[i - 1] - 1, ids[i], "key ids not consecutive");
            }
            if (ids[0] > 1_000_000L) sawAboveOneMillion = true;

            long[] again = DungeonGenerationPlan.build(WORLD_SEED, ax, az).keyIds();
            assertTrue(java.util.Arrays.equals(ids, again), "key ids not reproducible");

            // Mutating the returned array must not change the plan.
            ids[0] = -1L;
            assertTrue(plan.keyIds()[0] > 0, "plan key ids were mutated via clone");

            allKeyIds.add(again);
        }
        assertTrue(sawAboveOneMillion, "expected a first key id above 1e6 across sample");

        Set<Long> shared = new HashSet<>();
        Set<Long> overlaps = new HashSet<>();
        for (long[] ids : allKeyIds) {
            for (long id : ids) {
                if (!shared.add(id)) overlaps.add(id);
            }
        }
        assertTrue(overlaps.isEmpty(), "distinct anchors shared key ids: " + overlaps);
    }

    @Test
    void corridorCrossingFlagIsExactlyCountThreeAndOncePerDungeonTypesAreUnique() {
        List<long[]> anchors = acceptedAnchors(SAMPLE_SIZE);
        boolean sawCrossing = false;
        for (long[] anchor : anchors) {
            int ax = (int) anchor[0];
            int az = (int) anchor[1];
            DungeonGenerationPlan plan = DungeonGenerationPlan.build(WORLD_SEED, ax, az);

            Map<RoomKind, Integer> kindCounts = new HashMap<>();
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    DungeonGenerationPlan.Room room = plan.roomAt(ax + dx, az + dz);
                    if (room == null) continue;
                    assertEquals(room.corridorCrossing(),
                        room.cell() == DungeonLayout.CORRIDOR
                            && connectionCount(plan, ax, az, room) == 3,
                        "crossing flag mismatch at " + dx + "," + dz);
                    if (room.corridorCrossing()) sawCrossing = true;
                    if (room.positiveRoom()) {
                        kindCounts.merge(room.kind(), 1, Integer::sum);
                    }
                }
            }
            for (Map.Entry<RoomKind, Integer> entry : kindCounts.entrySet()) {
                if (entry.getKey().oncePerDungeon()) {
                    assertTrue(entry.getValue() <= 1,
                        "once-per-dungeon kind repeated: " + entry.getKey());
                }
            }
        }
        assertTrue(sawCrossing, "expected at least one corridor crossing across sample");
    }

    @Test
    void hintFromSlotMatchesLegacyUpperHalfRule() {
        assertFalse(DungeonGenerationPlan.hintFromSlot(0));
        assertFalse(DungeonGenerationPlan.hintFromSlot(13));
        assertTrue(DungeonGenerationPlan.hintFromSlot(14));
        assertTrue(DungeonGenerationPlan.hintFromSlot(26));
        assertTrue(DungeonGenerationPlan.hintFromSlot(27));
    }

    private static int connectionCount(DungeonGenerationPlan plan, int ax, int az,
        DungeonGenerationPlan.Room room) {
        int count = 0;
        if (room.connectionPX()) count++;
        if (room.connectionNX()) count++;
        if (room.connectionPZ()) count++;
        if (room.connectionNZ()) count++;
        return count;
    }

    private static void assertSameRoom(DungeonGenerationPlan.Room a, DungeonGenerationPlan.Room b) {
        assertNotNull(a);
        assertNotNull(b);
        assertEquals(a.gridI(), b.gridI());
        assertEquals(a.gridJ(), b.gridJ());
        assertEquals(a.cell(), b.cell());
        assertEquals(a.positiveRoom(), b.positiveRoom());
        assertSame(a.kind(), b.kind());
        assertEquals(a.connectionPX(), b.connectionPX());
        assertEquals(a.connectionNX(), b.connectionNX());
        assertEquals(a.connectionPZ(), b.connectionPZ());
        assertEquals(a.connectionNZ(), b.connectionNZ());
        assertEquals(a.corridorCrossing(), b.corridorCrossing());
        assertEquals(a.seed(), b.seed());
    }

    /**
     * Deterministically scan a finite fixed grid for anchors whose presence
     * roll passes, returning (chunkX, chunkZ) pairs. Asserts the sample is
     * non-empty rather than skipping.
     * @param minCount minimum anchors required
     * @return accepted anchors as [chunkX, chunkZ] long pairs
     */
    private static List<long[]> acceptedAnchors(int minCount) {
        List<long[]> result = new ArrayList<>();
        for (int x = -SCAN_RADIUS; x <= SCAN_RADIUS && result.size() < minCount; x++) {
            for (int z = -SCAN_RADIUS; z <= SCAN_RADIUS && result.size() < minCount; z++) {
                if (!DungeonGenerationPlan.hasDungeonAt(WORLD_SEED, x, z)) continue;
                result.add(new long[] {x, z});
            }
        }
        assertTrue(result.size() >= minCount,
            "expected >= " + minCount + " accepted anchors, got " + result.size());
        return result;
    }
}
