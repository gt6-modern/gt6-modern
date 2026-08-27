// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.gt6modern.core.fluid.FluidPhase;
import org.junit.jupiter.api.Test;

class FluidCapNozzleDefinitionTest {
    @Test
    void pinsAllSixLegacyRowsAndTheirLiteralProofMetadata() {
        assertEquals(Map.of(
            32059, new FluidCapNozzleDefinition(32059, "plastic", false, false),
            32058, new FluidCapNozzleDefinition(32058, "steel", false, false),
            32060, new FluidCapNozzleDefinition(32060, "stainless_steel", true, false),
            32061, new FluidCapNozzleDefinition(32061, "tungsten", true, true),
            32082, new FluidCapNozzleDefinition(32082, "tantalum_hafnium_carbide", false, true),
            32062, new FluidCapNozzleDefinition(32062, "adamantium", true, true)
        ), FluidCapNozzleDefinition.allByLegacyId());
    }

    @Test
    void acceptsGasAndPlasmaOnlyThenAppliesAcidProof() {
        var plastic = FluidCapNozzleDefinition.forLegacyId(32059);
        var stainless = FluidCapNozzleDefinition.forLegacyId(32060);
        assertTrue(FluidCapNozzleTransferPlan.isAllowed(plastic, FluidPhase.GAS, false));
        assertTrue(FluidCapNozzleTransferPlan.isAllowed(plastic, FluidPhase.PLASMA, false));
        assertFalse(FluidCapNozzleTransferPlan.isAllowed(plastic, FluidPhase.LIQUID, false));
        assertFalse(FluidCapNozzleTransferPlan.isAllowed(plastic, FluidPhase.SOLID, false));
        assertFalse(FluidCapNozzleTransferPlan.isAllowed(plastic, FluidPhase.GAS, true));
        assertTrue(FluidCapNozzleTransferPlan.isAllowed(stainless, FluidPhase.GAS, true));
    }

    @Test
    void magicProofDoesNotAlterActivationEligibility() {
        assertEquals(
            FluidCapNozzleTransferPlan.isAllowed(FluidCapNozzleDefinition.forLegacyId(32059), FluidPhase.GAS, false),
            FluidCapNozzleTransferPlan.isAllowed(FluidCapNozzleDefinition.forLegacyId(32082), FluidPhase.GAS, false)
        );
    }
}
