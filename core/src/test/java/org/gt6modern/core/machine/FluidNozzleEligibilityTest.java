// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.fluid.FluidPhase;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FluidNozzleEligibility} (zero test references): the shared legacy
 * {@code FL.gas} nozzle predicate (issue #282) whose decision line was previously duplicated in the
 * nozzle and cap-nozzle transfer plans. */
class FluidNozzleEligibilityTest {
    @Test
    void gasAndPlasmaAreAccepted() {
        assertTrue(FluidNozzleEligibility.isAllowed(false, FluidPhase.GAS, false));
        assertTrue(FluidNozzleEligibility.isAllowed(false, FluidPhase.PLASMA, false));
    }

    @Test
    void liquidsAndSolidsAreRejected() {
        assertFalse(FluidNozzleEligibility.isAllowed(true, FluidPhase.LIQUID, false));
        assertFalse(FluidNozzleEligibility.isAllowed(true, FluidPhase.SOLID, false));
    }

    @Test
    void acidicFluidRequiresAnAcidProofNozzle() {
        assertFalse(FluidNozzleEligibility.isAllowed(false, FluidPhase.GAS, true));
        assertTrue(FluidNozzleEligibility.isAllowed(true, FluidPhase.GAS, true));
        assertFalse(FluidNozzleEligibility.isAllowed(false, FluidPhase.PLASMA, true));
        assertTrue(FluidNozzleEligibility.isAllowed(true, FluidPhase.PLASMA, true));
    }

    @Test
    void nullPhaseIsRejected() {
        assertThrows(NullPointerException.class,
                () -> FluidNozzleEligibility.isAllowed(false, null, false));
    }
}
