// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.energy;

/** Whole-packet reception result; an explosive overcharge consumes the offered packets. */
public record EnergyReception(long acceptedPackets, long storedUnits, boolean overcharged) {
    public EnergyReception {
        if (acceptedPackets < 0 || storedUnits < 0) {
            throw new IllegalArgumentException("Energy reception values must be non-negative");
        }
    }
}
