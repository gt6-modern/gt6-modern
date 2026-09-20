// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

class MeasuringPotFluidPolicyTest {
    @Test void allFourSourceMaterialProofsAndInclusiveThermalBoundariesApply() {
        // Loader_MultiTileEntities2096–2099; ceramic uses melting, metals melting-50.
        int[] ids = {32738,32743,32744,32077};
        long[] melting = {2000,1943,3695,4263};
        long[] acceptedTemperature = {2000,1893,3645,4213};
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            assertTrue(MeasuringPotFluidPolicy.allows(id, melting[i], liquid(acceptedTemperature[i], false, false, false)));
            assertFalse(MeasuringPotFluidPolicy.allows(id, melting[i], liquid(acceptedTemperature[i] + 1, false, false, false)));
            assertEquals(i == 1 || i == 2, MeasuringPotFluidPolicy.allows(id, melting[i], liquid(300, true, false, false)));
            assertEquals(i >= 2, MeasuringPotFluidPolicy.allows(id, melting[i], liquid(300, false, true, false)));
            assertFalse(MeasuringPotFluidPolicy.allows(id, melting[i], liquid(300, false, false, true)));
            assertFalse(MeasuringPotFluidPolicy.allows(id, melting[i], new CeramicJugFluid(
                FluidId.gt6Modern("fixture"), 1, CeramicJugFluid.Phase.GAS, false, false, false, false, 300, "")));
        }
    }
    private static CeramicJugFluid liquid(long temperature, boolean acid, boolean magic, boolean power) {
        return new CeramicJugFluid(FluidId.gt6Modern("fixture"), 1, CeramicJugFluid.Phase.LIQUID,
            acid, false, magic, power, temperature, "");
    }
}
