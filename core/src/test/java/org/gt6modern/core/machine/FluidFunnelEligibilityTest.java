package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidPhase;
import org.junit.jupiter.api.Test;

class FluidFunnelEligibilityTest {
    @Test
    void allSixLegacyIdsCarryLiteralMaterialProofFlags() {
        assertEquals(6, FluidFunnelDefinition.allByLegacyId().size());
        assertEquals(new FluidFunnelDefinition(32723, "ceramic", false, false), FluidFunnelDefinition.forLegacyId(32723));
        assertEquals(new FluidFunnelDefinition(32724, "plastic", false, false), FluidFunnelDefinition.forLegacyId(32724));
        assertEquals(new FluidFunnelDefinition(32725, "stainless_steel", true, false), FluidFunnelDefinition.forLegacyId(32725));
        assertEquals(new FluidFunnelDefinition(32726, "tungsten", true, true), FluidFunnelDefinition.forLegacyId(32726));
        assertEquals(new FluidFunnelDefinition(32081, "tantalum_hafnium_carbide", false, true), FluidFunnelDefinition.forLegacyId(32081));
        assertEquals(new FluidFunnelDefinition(32727, "adamantium", true, true), FluidFunnelDefinition.forLegacyId(32727));
        assertThrows(IllegalArgumentException.class, () -> FluidFunnelDefinition.forLegacyId(32722));
    }

    @Test
    void catalogGasAndPlasmaAreRejectedBeforeTheAcidGate() {
        var catalog = CompleteFluidCatalog.loadDefault();
        var ceramic = FluidFunnelDefinition.forLegacyId(32723);
        assertEquals(FluidPhase.GAS, catalog.get(FluidId.parse("gt6modern:carbon_trioxide")).orElseThrow().phase());
        assertFalse(FluidFunnelEligibility.allows(ceramic, FluidPhase.GAS, false));
        assertEquals(2, catalog.entries().stream().filter(entry -> entry.phase() == FluidPhase.PLASMA).count());
        for (var plasma : catalog.entries().stream().filter(entry -> entry.phase() == FluidPhase.PLASMA).toList()) {
            assertFalse(FluidFunnelEligibility.allows(FluidFunnelDefinition.forLegacyId(32727), plasma.phase(), false));
        }
    }

    @Test
    void liquidIsAllowedThenExactAcidProofGateAppliesAndMagicProofIsMetadataOnly() {
        var catalog = CompleteFluidCatalog.loadDefault();
        assertEquals(FluidPhase.LIQUID, catalog.get(FluidId.parse("gt6modern:cryotheum")).orElseThrow().phase());
        var sulfuric = catalog.get(FluidId.parse("gt6modern:sulfuric_acid")).orElseThrow();
        var chloroauric = catalog.get(FluidId.parse("gt6modern:chloroauric_acid")).orElseThrow();
        assertTrue(LegacyTapFluidClassification.isCatalogAcid(sulfuric));
        assertTrue(LegacyTapFluidClassification.isCatalogAcid(chloroauric));
        assertFalse(FluidFunnelEligibility.allows(FluidFunnelDefinition.forLegacyId(32723), sulfuric.phase(), true));
        assertFalse(FluidFunnelEligibility.allows(FluidFunnelDefinition.forLegacyId(32081), chloroauric.phase(), true));
        assertTrue(FluidFunnelEligibility.allows(FluidFunnelDefinition.forLegacyId(32725), FluidPhase.LIQUID, true));
        assertTrue(FluidFunnelEligibility.allows(FluidFunnelDefinition.forLegacyId(32727), FluidPhase.LIQUID, true));
        assertTrue(FluidFunnelEligibility.allows(FluidFunnelDefinition.forLegacyId(32081), FluidPhase.LIQUID, false));
        assertFalse(FluidFunnelEligibility.allows(FluidFunnelDefinition.forLegacyId(32724), FluidPhase.LIQUID, true));
        assertTrue(FluidFunnelEligibility.allows(FluidFunnelDefinition.forLegacyId(32724), FluidPhase.LIQUID, false));
    }
}
