// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

/** Bounded transactional reservation used before a platform transfer is committed. */
public record TransportReservation(long acceptedUnits, long usedUnitsThisTick) {
    public TransportReservation {
        if (acceptedUnits < 0 || usedUnitsThisTick < 0) {
            throw new IllegalArgumentException("Transport reservation must be non-negative");
        }
    }
}
