// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Optional;

/** Result from a single conductor segment: the conducted output and the per-tick packet count.
 *
 * <p>D142: legacy overload never degrades or stops a packet at the segment level; it only raises
 * the wire BlockEntity's burn counter. This core result therefore carries no overload flag and no
 * duplicate of the caller-offered packet count.</p> */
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
