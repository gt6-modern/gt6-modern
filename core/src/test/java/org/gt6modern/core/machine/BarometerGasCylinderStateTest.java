// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.junit.jupiter.api.Test;

class BarometerGasCylinderStateTest {
    @Test
    void exactFourLegacyDefinitionsPreserveProofAndTemperatureLiterals() {
        assertEquals(List.of(32055, 32056, 32057, 32078),
            BarometerGasCylinderDefinition.all().stream().map(BarometerGasCylinderDefinition::legacyId).toList());
        assertEquals(List.of(
            "gt6modern:machine/fluid_tank/32055",
            "gt6modern:machine/fluid_tank/32056",
            "gt6modern:machine/fluid_tank/32057",
            "gt6modern:machine/fluid_tank/32078"
        ), BarometerGasCylinderDefinition.all().stream()
            .map(BarometerGasCylinderDefinition::id).toList());
        assertEquals(1_996, BarometerGasCylinderDefinition.STEEL.maximumTemperatureKelvin());
        // Loader_MultiTileEntities:2102 uses StainlessSteel.mMeltingPoint - 50;
        // the fixed material profile resolves 1943 K, so the inclusive limit is 1893 K.
        assertEquals(1_893, BarometerGasCylinderDefinition.STAINLESS_STEEL.maximumTemperatureKelvin());
        assertEquals(3_645, BarometerGasCylinderDefinition.TUNGSTEN.maximumTemperatureKelvin());
        assertEquals(4_213, BarometerGasCylinderDefinition.TANTALUM_HAFNIUM_CARBIDE.maximumTemperatureKelvin());
        assertFalse(BarometerGasCylinderDefinition.STEEL.acidProof());
        assertTrue(BarometerGasCylinderDefinition.STAINLESS_STEEL.acidProof());
        assertTrue(BarometerGasCylinderDefinition.TUNGSTEN.magicProof());
        assertTrue(BarometerGasCylinderDefinition.TANTALUM_HAFNIUM_CARBIDE.magicProof());
    }

    @Test
    void gasOnlyProofGateRejectsLiquidPlasmaConductingAndVariantProofFailures() {
        var steel = BarometerGasCylinderDefinition.STEEL;
        assertTrue(steel.allows(new BarometerGasCylinderDefinition.FluidProperties(true, false, false, false, false, 300)));
        assertFalse(steel.allows(new BarometerGasCylinderDefinition.FluidProperties(false, false, false, false, false, 300)));
        assertFalse(steel.allows(new BarometerGasCylinderDefinition.FluidProperties(true, false, false, true, false, 300)));
        assertFalse(steel.allows(new BarometerGasCylinderDefinition.FluidProperties(true, true, false, false, false, 300)));
        assertFalse(steel.allows(new BarometerGasCylinderDefinition.FluidProperties(true, false, true, false, false, 300)));
        assertFalse(steel.allows(new BarometerGasCylinderDefinition.FluidProperties(true, false, false, false, true, 300)));
        assertFalse(steel.allows(new BarometerGasCylinderDefinition.FluidProperties(true, false, false, false, false, 1_997)));
        assertTrue(BarometerGasCylinderDefinition.TUNGSTEN.allows(
            new BarometerGasCylinderDefinition.FluidProperties(true, false, true, false, true, 3_645)
        ));
    }

    @Test
    void eightStrictHitBandsAndBoundariesMatchLegacy() {
        BarometerGasCylinderState state = new BarometerGasCylinderState();
        state.setLimit(4_000);
        assertEquals(4_500, state.adjustFromHit(true, false, 15.0 / 16.0, false));
        assertEquals(4_600, state.adjustFromHit(true, false, 13.0 / 16.0, false));
        assertEquals(4_650, state.adjustFromHit(true, false, 11.0 / 16.0, false));
        assertEquals(4_660, state.adjustFromHit(true, false, 9.0 / 16.0, false));
        assertEquals(4_650, state.adjustFromHit(true, false, 7.0 / 16.0, false));
        assertEquals(4_600, state.adjustFromHit(true, false, 5.0 / 16.0, false));
        assertEquals(4_500, state.adjustFromHit(true, false, 3.0 / 16.0, false));
        assertEquals(4_000, state.adjustFromHit(true, false, 2.0 / 16.0, false));
        state.setLimit(1_000);
        assertEquals(990, state.adjustFromHit(true, false, 8.0 / 16.0, false));
        assertEquals(995, state.adjustFromHit(true, false, 11.0 / 16.0, true));
        assertEquals(995, state.adjustFromHit(false, false, 1.0, false));
        assertEquals(995, state.adjustFromHit(true, true, 1.0, false));
    }

    @Test
    void loweringLimitDoesNotLoseStoredGasAndSnapshotsFailClosed() {
        BarometerGasCylinderState state = new BarometerGasCylinderState();
        assertEquals(8_000, state.insert(new FluidVolume(StarterFluids.STEAM, 8_000), false));
        state.setLimit(100);
        assertEquals(8_000, state.contents().orElseThrow().amountMb());
        assertEquals(0, state.insert(new FluidVolume(StarterFluids.STEAM, 1), false));
        assertEquals(7_900, state.extract(StarterFluids.STEAM, 7_900, false));
        assertEquals(0, state.insert(new FluidVolume(StarterFluids.STEAM, 1_000), false));
        assertEquals(100, state.extract(StarterFluids.STEAM, 100, false));
        assertEquals(100, state.insert(new FluidVolume(StarterFluids.STEAM, 1_000), false));
        var saved = state.snapshot();
        assertThrows(IllegalArgumentException.class, () -> state.restore(
            new BarometerGasCylinderSnapshot(2, 100, Optional.empty())
        ));
        assertEquals(saved, state.snapshot());
    }
}
