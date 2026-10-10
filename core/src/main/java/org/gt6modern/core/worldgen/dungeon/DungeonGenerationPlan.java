// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.dungeon;

import java.util.Random;
import org.gt6modern.core.worldgen.WorldgenHashing;
import org.gt6modern.core.worldgen.dungeon.DungeonRoomCatalog.RoomKind;

/**
 * Immutable, anchor-derived dungeon plan (B00).
 *
 * <p>A dungeon anchor is any chunk coordinate passing the deterministic
 * eligibility predicate ({@link #isAnchorChunk(int,int)} plus the central
 * exclusion and the per-anchor 1-in-100 roll in
 * {@link #hasDungeonAt(long,int,int)}). The plan for a dungeon is a pure
 * function of (world seed, anchor chunk coordinate): building it never touches
 * a generation context, so independently generated neighboring chunks and
 * server restarts agree about the whole layout.</p>
 *
 * <p>The layout dimension is a legacy {@code 2 + 3 + nextInt(5)} grid, so its
 * occupied chunks span at most {@code -3..+3} from the anchor. The feature
 * rebuilds the plan for every candidate anchor within that window and places
 * only the current chunk's room. One per-anchor {@link Random}, reseeded from
 * the same anchor seed and with the presence-probability draw consumed first,
 * retains the row-major room-kind selection algorithm and the relative draw
 * order of the legacy code; this is not a claim of reproducing the exact
 * legacy random sequence, since color/layout timing and seed derivation were
 * modernized. Per-room decoration seeds are derived separately so that
 * placement-time failures cannot change which room types were chosen.</p>
 */
public final class DungeonGenerationPlan {
    private static final int MIN_SIZE = 3;
    private static final int MAX_SIZE = 7;
    private static final int ROOM_CHANCE = 6;
    /** Legacy central exclusion: {@code 256 + 7*16} blocks from origin. */
    private static final int CENTER_EXCLUSION = 256 + 7 * 16;
    /** Deterministic 1-in-100 anchor roll. */
    private static final int PROBABILITY = 100;
    private static final String STABLE_ID = "gt6modern:dungeon_gt";

    /** A single covered chunk cell of the layout, pre-resolved for placement. */
    public record Room(
        int gridI,
        int gridJ,
        byte cell,
        boolean positiveRoom,
        RoomKind kind,
        boolean connectionPX,
        boolean connectionNX,
        boolean connectionPZ,
        boolean connectionNZ,
        boolean corridorCrossing,
        long seed
    ) {}

    private final int anchorChunkX;
    private final int anchorChunkZ;
    private final int color;
    private final long[] keyIds;
    private final Room[][] grid;

    private DungeonGenerationPlan(int anchorChunkX, int anchorChunkZ, int color,
        long[] keyIds, Room[][] grid) {
        this.anchorChunkX = anchorChunkX;
        this.anchorChunkZ = anchorChunkZ;
        this.color = color;
        this.keyIds = keyIds;
        this.grid = grid;
    }

    /**
     * Read-only diagnostic: full layout width in chunks, including the two
     * empty border rows/columns. The layout is {@code 2 + 3..7}, i.e. 5..9.
     */
    public int sizeX() { return grid.length; }

    /**
     * Read-only diagnostic: full layout depth in chunks, including the two
     * empty border rows/columns. The layout is {@code 2 + 3..7}, i.e. 5..9.
     */
    public int sizeZ() { return grid[0].length; }

    /**
     * Legacy anchor eligibility (WorldgenDungeonGT L144): every 11th chunk,
     * and never within the central exclusion zone. Casts to long before abs
     * and before the block multiply to avoid overflow on far coordinates.
     */
    public static boolean isAnchorChunk(int chunkX, int chunkZ) {
        if (Math.abs((long) chunkX) % 11 != 5) return false;
        if (Math.abs((long) chunkZ) % 11 != 5) return false;
        long blockX = (long) chunkX * 16;
        long blockZ = (long) chunkZ * 16;
        return !(Math.abs(blockX) < CENTER_EXCLUSION
            && Math.abs(blockZ) < CENTER_EXCLUSION);
    }

    /**
     * Deterministic per-anchor dungeon presence: the modern stand-in for the
     * legacy {@code nextInt(mProbability) == 0} with mProbability = 100.
     */
    public static boolean hasDungeonAt(long worldSeed, int chunkX, int chunkZ) {
        if (!isAnchorChunk(chunkX, chunkZ)) return false;
        Random anchorRandom = new Random(anchorSeed(worldSeed, chunkX, chunkZ));
        return anchorRandom.nextInt(PROBABILITY) == 0;
    }

    /**
     * Build the immutable plan for an anchor passing
     * {@link #hasDungeonAt(long,int,int)}. Layout and row-major room-kind
     * selection come from one deterministically seeded per-anchor
     * {@link Random}, matching the legacy source-selection shape; only the
     * RNG input (stable anchor id) is modernized.
     */
    public static DungeonGenerationPlan build(long worldSeed, int anchorChunkX, int anchorChunkZ) {
        Random random = new Random(anchorSeed(worldSeed, anchorChunkX, anchorChunkZ));
        // Consume the same 1-in-100 probability draw that hasDungeonAt used for
        // this anchor, so the accepted-presence stream position is identical
        // before any further layout draws. Omitting this collapses every
        // accepted dungeon's nextInt(5) width to 3.
        random.nextInt(PROBABILITY);
        byte[][] layout = DungeonLayout.generate(random, MIN_SIZE, MAX_SIZE, ROOM_CHANCE);

        long firstId = 5 + Math.floorMod(
            WorldgenHashing.mix64(anchorSeed(worldSeed, anchorChunkX, anchorChunkZ)),
            Long.MAX_VALUE - 4);
        long[] keyIds = DungeonKeyPlan.generateKeyIds(firstId);

        int color = random.nextInt(16);

        java.util.Set<RoomKind> used = new java.util.HashSet<>();
        RoomKind[][] kinds = new RoomKind[layout.length][layout[0].length];
        for (int i = 1; i < layout.length - 1; i++) {
            for (int j = 1; j < layout[i].length - 1; j++) {
                if (layout[i][j] <= 0) continue;
                int connections = DungeonLayout.connectionCount(layout, i, j);
                RoomKind kind = connections == 1
                    ? DungeonRoomCatalog.draw(DungeonRoomCatalog.DEAD_END_ROOMS, used, random)
                    : DungeonRoomCatalog.draw(DungeonRoomCatalog.NORMAL_ROOMS, used, random);
                kinds[i][j] = kind;
                used.add(kind);
            }
        }

        Room[][] grid = new Room[layout.length][layout[0].length];
        for (int i = 0; i < layout.length; i++) {
            for (int j = 0; j < layout[i].length; j++) {
                byte cell = layout[i][j];
                boolean positive = cell > 0;
                RoomKind kind = positive ? kinds[i][j] : null;
                boolean px = i + 1 < layout.length && layout[i + 1][j] != 0;
                boolean nx = i - 1 >= 0 && layout[i - 1][j] != 0;
                boolean pz = j + 1 < layout[i].length && layout[i][j + 1] != 0;
                boolean nz = j - 1 >= 0 && layout[i][j - 1] != 0;
                boolean corridorCrossing =
                    cell == DungeonLayout.CORRIDOR && DungeonLayout.connectionCount(layout, i, j) == 3;
                long roomSeed = WorldgenHashing.mix64(
                    anchorSeed(worldSeed, anchorChunkX, anchorChunkZ)
                        ^ (0x9e37_79b9_7f4a_7c15L * (i + 1))
                        ^ (0xc2b2_ae3d_27d4_eb4fL * (j + 1)));
                grid[i][j] = new Room(i, j, cell, positive, kind, px, nx, pz, nz,
                    corridorCrossing, roomSeed);
            }
        }
        return new DungeonGenerationPlan(anchorChunkX, anchorChunkZ, color, keyIds, grid);
    }

    /**
     * The room occupying the given chunk, or {@code null} when the plan does
     * not cover it or the cell is empty (border/skeleton). The anchor chunk
     * exposes the layout centre cell.
     */
    public Room roomAt(int chunkX, int chunkZ) {
        int i = chunkX - anchorChunkX + grid.length / 2;
        int j = chunkZ - anchorChunkZ + grid[0].length / 2;
        if (i < 0 || j < 0 || i >= grid.length || j >= grid[0].length) return null;
        Room room = grid[i][j];
        if (room.cell() == 0) return null;
        return room;
    }

    public int anchorChunkX() { return anchorChunkX; }
    public int anchorChunkZ() { return anchorChunkZ; }
    public int color() { return color; }
    /** Shared key ids; a copy, so callers cannot mutate the plan. */
    public long[] keyIds() { return keyIds.clone(); }
    /** Terrain-agnostic hint helper: the legacy upper-half shelf hint. */
    public static boolean hintFromSlot(int logicalSlot) {
        return logicalSlot >= DungeonKeyPlan.SHELF_SLOT_COUNT / 2;
    }

    private static long anchorSeed(long worldSeed, int chunkX, int chunkZ) {
        long mixed = WorldgenHashing.stableIdHash(STABLE_ID);
        mixed = WorldgenHashing.mix64(mixed ^ worldSeed);
        mixed = WorldgenHashing.mix64(mixed ^ (0x9e37_79b9_7f4a_7c15L * ((long) chunkX + 1)));
        mixed = WorldgenHashing.mix64(mixed ^ (0xc2b2_ae3d_27d4_eb4fL * ((long) chunkZ + 1)));
        return mixed;
    }
}
