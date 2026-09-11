// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Optional;

/**
 * Result from a single conductor segment.
 *
 * <p>The offered packet is either conducted (output present, minus per-segment
 * loss) or fully rejected by this segment (output empty). Legacy GT6 wires do
 * not degrade or stop an over-limit packet at the segment level; overload is a
 * BlockEntity burn-counter concern (MultiTileEntityWireElectric
 * addToEnergyTransferred / onTick2), so no overload flag belongs here.</p>
 */
public record EnergyConductionResult(
    Optional<EnergyPacket> output,
    long packetsThisTick
) {
    public EnergyConductionResult {
        if (packetsThisTick < 0) {
            throw new IllegalArgumentException("Conduction values must be non-negative");
        }
        output = output == null ? Optional.empty() : output;
    }
}
