// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Objects;

/** A family-qualified packet offer with signed size and positive whole-packet count. */
public record EnergyPacket(EnergyTypeId energyType, long signedSize, long packetCount) {
    public EnergyPacket {
        Objects.requireNonNull(energyType, "energyType");
        if (signedSize == 0) {
            throw new IllegalArgumentException("Energy packet size must not be zero");
        }
        if (packetCount <= 0) {
            throw new IllegalArgumentException("Energy packet count must be positive");
        }
        totalAbsoluteUnits(signedSize, packetCount);
    }

    public long absoluteSize() {
        return Math.absExact(signedSize);
    }

    public long totalAbsoluteUnits() {
        return totalAbsoluteUnits(signedSize, packetCount);
    }

    private static long totalAbsoluteUnits(long size, long count) {
        return Math.multiplyExact(Math.absExact(size), count);
    }
}
