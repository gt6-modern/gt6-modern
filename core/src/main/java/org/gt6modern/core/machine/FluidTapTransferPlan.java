// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.OptionalLong;
import org.gt6modern.core.fluid.FluidPhase;

/** Pure decision boundary for a tap click; platform code owns the actual handler transaction. */
public final class FluidTapTransferPlan {
    private FluidTapTransferPlan() {
    }

    /**
     * Returns no plan for legacy-rejected gas/acid contents.  The cap follows the
     * empty-hand top-open target path: lava is 1000 mB, material-bound fluids use
     * their material unit amount, and all other fluids use 250 mB.
     */
    public static OptionalLong targetFillLimit(
        FluidTapDefinition tap,
        FluidPhase phase,
        String legacyFluidName,
        boolean lava,
        OptionalLong materialUnitAmountMb
    ) {
        Objects.requireNonNull(tap, "tap");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(materialUnitAmountMb, "materialUnitAmountMb");
        if (!isAllowed(tap, phase, legacyFluidName)) {
            return OptionalLong.empty();
        }
        if (lava) return OptionalLong.of(1_000);
        if (materialUnitAmountMb.isPresent() && materialUnitAmountMb.getAsLong() > 0) {
            return OptionalLong.of(materialUnitAmountMb.getAsLong());
        }
        return OptionalLong.of(250);
    }

    /** The common eligibility check used by both held-container and empty-hand paths. */
    public static boolean isAllowed(
        FluidTapDefinition tap,
        FluidPhase phase,
        String legacyFluidName
    ) {
        return isAllowed(tap, phase, LegacyTapFluidClassification.isLegacyAcidName(legacyFluidName));
    }

    /** Compatibility-independent form used after the platform resolves catalog acid metadata. */
    public static boolean isAllowed(FluidTapDefinition tap, FluidPhase phase, boolean acidic) {
        Objects.requireNonNull(tap, "tap");
        Objects.requireNonNull(phase, "phase");
        return phase != FluidPhase.GAS && phase != FluidPhase.PLASMA
            && (tap.acidProof() || !acidic);
    }
}
