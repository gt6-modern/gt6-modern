// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class GasCylinderThermalParityTest {
    @Test void stainlessCylinderUsesResolvedAlloyMeltingMinusFiftyInclusive() {
        // Loader_MultiTileEntities2102 uses StainlessSteel.mMeltingPoint - 50.
        // Verified F08 factory/uumAloy evaluation: StainlessSteel=1943K, therefore1893K.
        var cylinder = BarometerGasCylinderDefinition.STAINLESS_STEEL;
        assertTrue(cylinder.allows(new BarometerGasCylinderDefinition.FluidProperties(
            true, false, false, false, false, 1893)), "Safe source-temperature gas was rejected by stale alloy fallback");
        assertFalse(cylinder.allows(new BarometerGasCylinderDefinition.FluidProperties(
            true, false, false, false, false, 1894)), "Above-source-temperature gas was accepted");
    }
}
