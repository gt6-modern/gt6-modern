// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;
import java.util.Objects;
import org.gt6modern.core.fluid.FluidPhase;

/** Legacy funnel eligibility: gases/plasma rejected; acid requires acid-proof material. */
public final class FluidFunnelEligibility {
    private FluidFunnelEligibility() {
    }

    /**
     * {@code FL.gas} rejects both catalog gases and plasma before the literal acid-proof
     * gate. Magic proof remains registration metadata: legacy activation never reads it.
     */
    public static boolean allows(FluidFunnelDefinition funnel, FluidPhase phase, boolean acid) {
        Objects.requireNonNull(funnel, "funnel");
        Objects.requireNonNull(phase, "phase");
        return phase != FluidPhase.GAS && phase != FluidPhase.PLASMA
            && (funnel.acidProof() || !acid);
    }
}
