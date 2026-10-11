// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.portal;

import java.util.Arrays;

/**
 * Per-portal redstone/comparator relay state machine: staged samples, the
 * committed emitted values and the 20-tick drop debounce, ported from the
 * legacy portal redstone arrays.
 *
 * <p>Legacy anchor: {@code MultiTileEntityMiniPortal} keeps
 * {@code mRedstone/mComparator} (emitted), {@code xRedstone/xComparator}
 * (staged writes from the paired portal, {@code -1} = no fresh sample) and
 * {@code wRedstone/wComparator} (debounce counters). While paired, each portal
 * samples its own six faces every tick and max-latches
 * ({@code UT.Code.bind_(old, 15, incoming)}) the value into the paired
 * portal's staged array at the <em>opposite</em> face index; the receiver
 * commits staged values at tick start, emits, and only zeroes a face after
 * 20 ticks without a fresh sample. Because the writer stores at the opposite
 * index and the emitter reads through the same opposite flip
 * ({@code isProvidingWeakPower(OPOS[aSide]) → mRedstone[OPOS[aSide]]}), the
 * relay is face-preserving end to end: a signal entering face F of one portal
 * leaves face F of the other. Faces use the canonical index order
 * down, up, north, south, west, east (net.minecraft Direction ordinal).</p>
 *
 * <p>The state is in-memory only, like legacy: nothing here is persisted.</p>
 */
public final class PortalRedstoneRelay {
    public static final int FACES = 6;
    private static final int MAX_SIGNAL = 15;
    /** Legacy debounce: {@code wRedstone[tSide] >= 20} before a face drops to zero. */
    public static final int DROP_DEBOUNCE_TICKS = 20;

    private final int[] stagedRedstone = filled(-1);
    private final int[] stagedComparator = filled(-1);
    private final int[] redstone = new int[FACES];
    private final int[] comparator = new int[FACES];
    private final int[] waitRedstone = new int[FACES];
    private final int[] waitComparator = new int[FACES];

    private static int[] filled(int value) {
        int[] result = new int[FACES];
        Arrays.fill(result, value);
        return result;
    }

    /**
     * One staged write from the paired portal; several writes and repeated
     * ticks accumulate with a 0..15 max latch while a fresh sample is pending.
     */
    public void stage(int face, int redstoneIn, int comparatorIn) {
        if (face < 0 || face >= FACES) throw new IllegalArgumentException("face: " + face);
        stagedRedstone[face] = Math.max(stagedRedstone[face], clamp(redstoneIn));
        stagedComparator[face] = Math.max(stagedComparator[face], clamp(comparatorIn));
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(MAX_SIGNAL, value));
    }

    /**
     * Legacy {@code onTickStart} receiver phase: commit fresh staged samples
     * (legacy {@code xRedstone[tSide] >= 0}), otherwise age the debounce and
     * drop faces that saw no fresh sample for {@value #DROP_DEBOUNCE_TICKS}
     * ticks ({@code wRedstone[tSide] >= 20}).
     *
     * @return {@code true} when any emitted value changed and block updates are due
     */
    public boolean commitTick() {
        boolean changed = false;
        changed |= commitFace(stagedRedstone, redstone, waitRedstone);
        changed |= commitFace(stagedComparator, comparator, waitComparator);
        return changed;
    }

    private static boolean commitFace(int[] staged, int[] committed, int[] wait) {
        boolean changed = false;
        for (int face = 0; face < FACES; face++) {
            if (staged[face] >= 0) {
                if (committed[face] != staged[face]) {
                    committed[face] = staged[face];
                    changed = true;
                }
                staged[face] = -1;
                wait[face] = 0;
            } else if (wait[face] >= DROP_DEBOUNCE_TICKS) {
                if (committed[face] != 0) {
                    committed[face] = 0;
                    changed = true;
                }
            } else {
                wait[face]++;
            }
        }
        return changed;
    }

    /**
     * Legacy {@code disableThisPortal}: the emitted values zero immediately and
     * the staged arrays hold a fresh zero sample so the next commit propagates
     * the zero through the pairing partner's own tick.
     */
    public void disable() {
        Arrays.fill(redstone, 0);
        Arrays.fill(comparator, 0);
        Arrays.fill(waitRedstone, 0);
        Arrays.fill(waitComparator, 0);
        Arrays.fill(stagedRedstone, 0);
        Arrays.fill(stagedComparator, 0);
    }

    /**
     * Fresh zero sample for the pending (staged) arrays only: the paired
     * portal's own next commit propagates the zero. Committed emitted values,
     * debounce counters, activity and wait state are intentionally untouched.
     */
    public void stageFreshZero() {
        Arrays.fill(stagedRedstone, 0);
        Arrays.fill(stagedComparator, 0);
    }

    /** Emitted weak-redstone on the given face (legacy {@code mRedstone[face]}). */
    public int redstoneOut(int face) {
        if (face < 0 || face >= FACES) throw new IllegalArgumentException("face: " + face);
        return redstone[face];
    }

    /** Emitted comparator strength on the given face (legacy {@code mComparator[face]}). */
    public int comparatorOut(int face) {
        if (face < 0 || face >= FACES) throw new IllegalArgumentException("face: " + face);
        return comparator[face];
    }

    /** Strongest committed comparator face; the modern analog-output channel is unsided. */
    public int comparatorOutMax() {
        int result = 0;
        for (int face = 0; face < FACES; face++) result = Math.max(result, comparator[face]);
        return result;
    }
}
