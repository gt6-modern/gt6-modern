// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fluid.FluidPhase;

/** Pure eligibility for a legacy cap nozzle's held-container-to-host transfer. */
public final class FluidCapNozzleTransferPlan {
    private FluidCapNozzleTransferPlan() { }

    /**
     * The legacy activation path calls {@code FL.gas(..., false)}, not the ordinary
     * nozzle drain predicate: GAS and PLASMA pass; liquid and solid do not. The
     * {@code magicProof} NBT is literal registration metadata and is not read here.
     */
    public static boolean isAllowed(FluidCapNozzleDefinition nozzle, FluidPhase phase, boolean acidic) {
        Objects.requireNonNull(nozzle, "nozzle");
        Objects.requireNonNull(phase, "phase");
        return (phase == FluidPhase.GAS || phase == FluidPhase.PLASMA)
            && (nozzle.acidProof() || !acidic);
    }
}
