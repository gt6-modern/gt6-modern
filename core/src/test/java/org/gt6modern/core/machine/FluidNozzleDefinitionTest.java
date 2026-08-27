// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.gt6modern.core.fluid.FluidPhase;
import org.junit.jupiter.api.Test;

class FluidNozzleDefinitionTest {
    @Test
    void pinsAllSixLegacyRegistrationsIncludingMagicMetadata() {
        assertEquals(Map.of(
            32747, new FluidNozzleDefinition(32747, "plastic", false, false),
            32746, new FluidNozzleDefinition(32746, "steel", false, false),
            32748, new FluidNozzleDefinition(32748, "stainless_steel", true, false),
            32749, new FluidNozzleDefinition(32749, "tungsten", true, true),
            32079, new FluidNozzleDefinition(32079, "tantalum_hafnium_carbide", false, true),
            32750, new FluidNozzleDefinition(32750, "adamantium", true, true)
        ), FluidNozzleDefinition.allByLegacyId());
    }

    @Test
    void acceptsOnlyLegacyGasPhasesThenAppliesAcidProof() {
        FluidNozzleDefinition plastic = FluidNozzleDefinition.forLegacyId(32747);
        FluidNozzleDefinition stainless = FluidNozzleDefinition.forLegacyId(32748);
        assertTrue(FluidNozzleTransferPlan.isAllowed(plastic, FluidPhase.GAS, false));
        assertTrue(FluidNozzleTransferPlan.isAllowed(plastic, FluidPhase.PLASMA, false));
        assertFalse(FluidNozzleTransferPlan.isAllowed(plastic, FluidPhase.LIQUID, false));
        assertFalse(FluidNozzleTransferPlan.isAllowed(plastic, FluidPhase.SOLID, false));
        assertFalse(FluidNozzleTransferPlan.isAllowed(plastic, FluidPhase.GAS, true));
        assertTrue(FluidNozzleTransferPlan.isAllowed(stainless, FluidPhase.GAS, true));
    }

    @Test
    void magicProofDoesNotChangeEligibility() {
        assertEquals(
            FluidNozzleTransferPlan.isAllowed(FluidNozzleDefinition.forLegacyId(32747), FluidPhase.GAS, false),
            FluidNozzleTransferPlan.isAllowed(FluidNozzleDefinition.forLegacyId(32079), FluidPhase.GAS, false)
        );
    }
}
