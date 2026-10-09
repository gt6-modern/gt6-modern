// SPDX-License-Identifier: AGPL-3.0-or-later
// Current source templates only: legacy 8000/8200, pinned Loader_MultiTileEntities.java:145-146,186 (base0).
package org.gt6modern.core.machine.storage;


import java.util.Optional;

import org.gt6modern.core.machine.MachineCatalogEntry;

public record HopperProfile(boolean queue, int slots) {

    /** Legacy ordinary hopper ID base. */
    private static final int BASE_ORDINARY = 8000;

    /** Legacy queued hopper ID base. */
    private static final int BASE_QUEUE = 8200;

    public HopperProfile {
        int min = queue ? 2 : 1;
        if (slots < min || slots > 36) {
            throw new IllegalArgumentException(
                    "slots must be in [" + min + ", 36] for queue=" + queue + ", got " + slots);
        }
    }

    /**
     * Resolves the profile for a catalog entry, if it is exactly one of the
     * hopper machine classes.
     *
     * @param entry the catalog entry to inspect, may be {@code null}
     * @return the hopper profile, or {@link Optional#empty()} if the entry is
     *         {@code null} or not an exact hopper class
     * @throws IllegalArgumentException if the entry is a hopper with an
     *         unknown legacy base id
     */
    public static Optional<HopperProfile> forEntry(MachineCatalogEntry entry) {
        if (entry == null) {
            return Optional.empty();
        }

        String legacyClass = entry.legacyClass();
        boolean ordinary = "MultiTileEntityHopper".equals(legacyClass);
        boolean queued = "MultiTileEntityQueueHopper".equals(legacyClass);
        if (!ordinary && !queued) {
            return Optional.empty();
        }

        boolean queue = queued;
        int base = entry.legacyId() - (queue ? BASE_QUEUE : BASE_ORDINARY);
        int sourceSlots = sourceSlots(base);
        int slots = Math.max(queue ? 2 : 1, sourceSlots);
        return Optional.of(new HopperProfile(queue, slots));
    }

    private static int sourceSlots(int base) {
        switch (base) {
            // slots = 1
            case 0:
                return 1;

            default:
                throw new IllegalArgumentException("Unknown hopper base id: " + base);
        }
    }
}
