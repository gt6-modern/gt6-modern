// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fluid.FluidPhase;

/**
 * Pure legacy nozzle eligibility.  The controller owns voiding and all empty-hand
 * compatibility branches; voiding deliberately happens before this plan is consulted.
 */
public final class FluidNozzleTransferPlan {
    private FluidNozzleTransferPlan() {
    }

    /**
     * Legacy {@code FL.gas} is the positive predicate for nozzles: catalog GAS and
     * PLASMA pass, liquids and solids do not.  Magic proof is registration metadata only;
     * the pinned nozzle activation code never reads it.
     */
    public static boolean isAllowed(FluidNozzleDefinition nozzle, FluidPhase phase, boolean acidic) {
        Objects.requireNonNull(nozzle, "nozzle");
        Objects.requireNonNull(phase, "phase");
        return (phase == FluidPhase.GAS || phase == FluidPhase.PLASMA)
            && (nozzle.acidProof() || !acidic);
    }
}
