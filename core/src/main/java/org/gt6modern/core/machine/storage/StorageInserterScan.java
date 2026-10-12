// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import java.util.function.BooleanSupplier;

/** The stateless, bounded column order of legacy Storage Inserter 32751. */
public final class StorageInserterScan {
    private StorageInserterScan() {
    }

    @FunctionalInterface
    public interface ColumnCheck {
        /** Inspects one floor column; true stops this direction, false continues it. */
        boolean stops(int x, int floorY, int z);
    }

    /**
     * Starts one block beyond the clicked face. World predicates and transfers belong to
     * the caller. A successful descent probe also visits its column, and the center is
     * deliberately visited again once per ray. No visits are deduplicated.
     */
    public static void scan(int seedX, int seedY, int seedZ, boolean onlyHand,
                            BooleanSupplier handEmpty, ColumnCheck column) {
        int floorY = seedY;
        for (int probe = 0; probe < 7; probe++) {
            if (!column.stops(seedX, --floorY, seedZ)) {
                break;
            }
            if (probe == 6) {
                return;
            }
        }

        boolean positiveX = true;
        boolean negativeX = true;
        boolean positiveZ = true;
        boolean negativeZ = true;
        for (int distance = 0; distance < 50
                && (positiveX || negativeX || positiveZ || negativeZ); distance++) {
            if (onlyHand && handEmpty.getAsBoolean()) return;
            if (positiveX && column.stops(seedX + distance, floorY, seedZ)) {
                positiveX = false;
            }
            if (onlyHand && handEmpty.getAsBoolean()) return;
            if (negativeX && column.stops(seedX - distance, floorY, seedZ)) {
                negativeX = false;
            }
            if (onlyHand && handEmpty.getAsBoolean()) return;
            if (positiveZ && column.stops(seedX, floorY, seedZ + distance)) {
                positiveZ = false;
            }
            if (onlyHand && handEmpty.getAsBoolean()) return;
            if (negativeZ && column.stops(seedX, floorY, seedZ - distance)) {
                negativeZ = false;
            }
        }
    }
}
