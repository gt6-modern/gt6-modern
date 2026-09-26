// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.ArrayList;
import java.util.List;

/**
 * Semantic 36-slot Bumbliary inventory model.
 *
 * <p>Slot layout is the legacy GUI layout (pinned legacy {@code 3703e403},
 * {@code MultiTileEntityBumbliary}): the royal slot 13, the dedicated drone slot 22,
 * 18 comb slots, 7 general drone slots and 9 dead slots. Bee stacks merge only when
 * species, caste, scan state and genes all match (legacy item-stack equality), capped
 * at 64; the royal slot always holds exactly one bee.</p>
 */
public final class BumbliaryInventory {

    /** One bee stack living in a drone or dead slot. */
    public record BeeStack(BumbleBee bee, int count) {
        public BeeStack {
            java.util.Objects.requireNonNull(bee, "bee");
            if (count < 1 || count > 64) throw new IllegalArgumentException("bee stack size: " + count);
        }

        public boolean matches(BumbleBee other) {
            return bee.speciesId() == other.speciesId()
                && bee.caste() == other.caste()
                && bee.scanned() == other.scanned()
                && bee.genes().equals(other.genes());
        }
    }

    /** One comb stack living in a comb slot (legacy comb stacks cap at 64). */
    public record CombStack(BumbleComb comb, int count) {
        public CombStack {
            java.util.Objects.requireNonNull(comb, "comb");
            if (count < 1 || count > 64) throw new IllegalArgumentException("comb stack size: " + count);
        }
    }

    public static final int SLOT_COUNT = 36;
    public static final int SLOT_ROYAL = 13;
    public static final int SLOT_DRONE = 22;
    public static final int[] COMB_SLOTS = {
        0, 1, 2, 6, 7, 8, 9, 10, 11, 15, 16, 17, 18, 19, 20, 24, 25, 26};
    public static final int[] DRONE_SLOTS = {3, 4, 5, 12, 14, 21, 23};
    public static final int[] DEAD_SLOTS = {27, 28, 29, 30, 31, 32, 33, 34, 35};

    private BumbleBee royal;
    // The dedicated drone slot 22 is a single slot; a fixed-size list keeps index
    // arithmetic identical to the other slot groups.
    private final List<BeeStack> dedicatedDrone =
        new ArrayList<>(java.util.Arrays.asList(new BeeStack[] {null}));
    private final List<BeeStack> droneSlots = new ArrayList<>(DRONE_SLOTS.length);
    private final List<BeeStack> deadSlots = new ArrayList<>(DEAD_SLOTS.length);
    private final List<CombStack> combSlots = new ArrayList<>(COMB_SLOTS.length);

    public BumbliaryInventory() {
        for (int i = 0; i < DRONE_SLOTS.length; i++) droneSlots.add(null);
        for (int i = 0; i < DEAD_SLOTS.length; i++) deadSlots.add(null);
        for (int i = 0; i < COMB_SLOTS.length; i++) combSlots.add(null);
    }

    public BumbleBee royal() {
        return royal;
    }

    public void setRoyal(BumbleBee bee) {
        this.royal = bee;
    }

    public List<BeeStack> dedicatedDrone() {
        return dedicatedDrone;
    }

    public List<BeeStack> droneSlots() {
        return droneSlots;
    }

    public List<BeeStack> deadSlots() {
        return deadSlots;
    }

    public List<CombStack> combSlots() {
        return combSlots;
    }

    /** Legacy {@code addStackToSlot} merge semantics; returns false when nothing fit. */
    public boolean insertDrone(BumbleBee bee, int count) {
        return insertBee(dedicatedDrone, bee, count) || insertBee(droneSlots, bee, count);
    }

    public boolean insertDead(BumbleBee bee, int count) {
        return insertBee(deadSlots, bee, count);
    }

    public boolean insertComb(BumbleComb comb, int count) {
        for (int i = 0; i < combSlots.size(); i++) {
            CombStack existing = combSlots.get(i);
            if (existing != null && existing.comb().equals(comb) && existing.count() < 64) {
                int merged = Math.min(64, existing.count() + count);
                combSlots.set(i, new CombStack(comb, merged));
                int leftover = count - (merged - existing.count());
                if (leftover <= 0) return true;
                count = leftover;
            }
        }
        for (int i = 0; i < combSlots.size(); i++) {
            if (combSlots.get(i) == null) {
                combSlots.set(i, new CombStack(comb, Math.min(64, count)));
                count -= Math.min(64, count);
                if (count <= 0) return true;
            }
        }
        return false;
    }

    private static boolean insertBee(List<BeeStack> slots, BumbleBee bee, int count) {
        for (int i = 0; i < slots.size(); i++) {
            BeeStack existing = slots.get(i);
            if (existing != null && existing.matches(bee) && existing.count() < 64) {
                int merged = Math.min(64, existing.count() + count);
                slots.set(i, new BeeStack(bee, merged));
                int leftover = count - (merged - existing.count());
                if (leftover <= 0) return true;
                count = leftover;
            }
        }
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i) == null) {
                slots.set(i, new BeeStack(bee, Math.min(64, count)));
                count -= Math.min(64, count);
                if (count <= 0) return true;
            }
        }
        return false;
    }

    /** Removes or decrements one slot entry; legacy {@code slotKill}/{@code slotTake} carrier. */
    public static void clearSlot(List<BeeStack> slots, int index) {
        slots.set(index, null);
    }

    public static void decrement(List<BeeStack> slots, int index, int amount) {
        BeeStack stack = slots.get(index);
        if (stack == null) return;
        if (stack.count() <= amount) {
            slots.set(index, null);
        } else {
            slots.set(index, new BeeStack(stack.bee(), stack.count() - amount));
        }
    }
}
