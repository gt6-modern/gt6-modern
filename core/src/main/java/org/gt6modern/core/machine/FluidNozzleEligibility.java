// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fluid.FluidPhase;

/**
 * Shared legacy nozzle eligibility predicate (issue #282).
 *
 * <p>Legacy {@code FL.gas} is the positive predicate: catalog GAS and PLASMA
 * pass, liquids and solids do not; the acidic branch consults the nozzle's
 * {@code acidProof} registration flag. Both the nozzle and cap-nozzle
 * transfer plans previously duplicated this decision line for line.</p>
 */
final class FluidNozzleEligibility {
    private FluidNozzleEligibility() {
    }

    static boolean isAllowed(boolean acidProof, FluidPhase phase, boolean acidic) {
        Objects.requireNonNull(phase, "phase");
        return (phase == FluidPhase.GAS || phase == FluidPhase.PLASMA)
            && (acidProof || !acidic);
    }
}
