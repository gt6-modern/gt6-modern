// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;

/** Stable replay identity for one legacy-sized clay-pit candidate. */
public record ClayPitCandidate(int schedulingChunkX, int schedulingChunkZ)
        implements Comparable<ClayPitCandidate> {
    public static final int SHAPE_SIZE_BLOCKS = 48;
    public static final int ANCHOR_OFFSET_BLOCKS = -16;
    /** Existing W-F2a salt; kept public and byte-for-byte stable for data-pack reuse. */
    public static final long VANILLA_SELECTION_SALT = 0x6f73_50dd_4a4f_2c89L;

    public int anchorBlockX() {
        return Math.addExact(Math.multiplyExact(schedulingChunkX, 16), ANCHOR_OFFSET_BLOCKS);
    }

    public int anchorBlockZ() {
        return Math.addExact(Math.multiplyExact(schedulingChunkZ, 16), ANCHOR_OFFSET_BLOCKS);
    }

    public int centerBlockX() {
        return Math.addExact(Math.multiplyExact(schedulingChunkX, 16), 7);
    }

    public int centerBlockZ() {
        return Math.addExact(Math.multiplyExact(schedulingChunkZ, 16), 7);
    }

    public boolean isSelected(long worldSeed, int chance, int divider) {
        return isSelected(worldSeed, chance, divider, VANILLA_SELECTION_SALT);
    }

    public boolean isSelected(long worldSeed, int chance, int divider, long selectionSalt) {
        if (chance < 0 || divider <= 0 || chance > divider) {
            throw new IllegalArgumentException("Chance must be between zero and divider");
        }
        if (selectionSalt == 0L) {
            throw new IllegalArgumentException("Selection salt must not be zero");
        }
        if (chance == 0) {
            return false;
        }
        if (chance == divider) {
            return true;
        }
        long seed = mix64(worldSeed ^ selectionSalt);
        seed = mix64(seed ^ (long) schedulingChunkX * 0x632b_e59b_d9b4_e019L);
        seed = mix64(seed ^ (long) schedulingChunkZ * 0x9e37_79b9_7f4a_7c15L);
        return Long.remainderUnsigned(seed, divider) < chance;
    }

    /** Returns the nine scheduling chunks whose 48x48 shapes can touch this chunk. */
    public static List<ClayPitCandidate> candidatesIntersectingChunk(int chunkX, int chunkZ) {
        List<ClayPitCandidate> candidates = new ArrayList<>(9);
        for (int candidateX = Math.subtractExact(chunkX, 1);
             candidateX <= Math.addExact(chunkX, 1);
             candidateX++) {
            for (int candidateZ = Math.subtractExact(chunkZ, 1);
                 candidateZ <= Math.addExact(chunkZ, 1);
                 candidateZ++) {
                candidates.add(new ClayPitCandidate(candidateX, candidateZ));
            }
        }
        return List.copyOf(candidates);
    }

    @Override
    public int compareTo(ClayPitCandidate other) {
        int xOrder = Integer.compare(schedulingChunkX, other.schedulingChunkX);
        return xOrder != 0 ? xOrder : Integer.compare(schedulingChunkZ, other.schedulingChunkZ);
    }

    private static long mix64(long value) {
        long mixed = value;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58_476d_1ce4_e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d0_49bb_1331_11ebL;
        return mixed ^ (mixed >>> 31);
    }
}
