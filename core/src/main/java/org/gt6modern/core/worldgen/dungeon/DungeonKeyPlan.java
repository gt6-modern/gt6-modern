// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.dungeon;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Legacy-fidelity dungeon key plan, ported from
 * {@code WorldgenDungeonGT.generate} (L161-173) and
 * {@code gregapi/data/IL.java} L518.
 */
public final class DungeonKeyPlan {
    /** legacy KEYS_CHEAP: {Brass, Bronze, Iron, Lead, Tin}. */
    public static final List<String> KEY_MATERIALS =
        List.of("brass", "bronze", "iron", "lead", "tin");

    /** legacy Barracks key slot roll: next(28) over the 2x14 shelf slots. */
    public static final int SHELF_SLOT_COUNT = 28;

    private DungeonKeyPlan() {}

    /**
     * legacy L170-171: {@code ids[0] = 1 + max(random component, nanoTime)},
     * then each following id is the previous minus one (five consecutive ids).
     */
    public static long[] generateKeyIds(long firstId) {
        long[] ids = new long[KEY_MATERIALS.size()];
        ids[0] = firstId;
        for (int i = 1; i < ids.length; i++) ids[i] = ids[i - 1] - 1;
        return ids;
    }

    /** legacy L170: the first id is {@code 1 + max(nextInt(1000000), nanoTime)}. */
    public static long firstKeyId(RandomGenerator random, long nanoTime) {
        return 1 + Math.max(random.nextInt(1000000), nanoTime);
    }

    /** legacy L115: {@code tKeySlot = next(28)}. */
    public static int assignKeySlot(RandomGenerator random) {
        return random.nextInt(SHELF_SLOT_COUNT);
    }

    /** legacy L173: the i-th key stack is named "Key #(i+1)". */
    public static String keyDisplayName(int index) {
        return "Key #" + (index + 1);
    }
}
