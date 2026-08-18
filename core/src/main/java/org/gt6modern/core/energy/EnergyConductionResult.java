// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Optional;

/** Result from a single conductor segment. */
public record EnergyConductionResult(
    long transferredPackets,
    Optional<EnergyPacket> output,
    boolean overloaded,
    long packetsThisTick
) {
    public EnergyConductionResult {
        if (transferredPackets < 0 || packetsThisTick < 0) {
            throw new IllegalArgumentException("Conduction values must be non-negative");
        }
        output = output == null ? Optional.empty() : output;
    }
}
