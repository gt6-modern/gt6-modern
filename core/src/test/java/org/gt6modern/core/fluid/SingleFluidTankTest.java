// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class SingleFluidTankTest {
    @Test
    void insertExtractAndSimulationAreBoundedWithoutDuplication() {
        SingleFluidTank tank = new SingleFluidTank(1_000);

        assertEquals(1_000, tank.insert(new FluidVolume(StarterFluids.WATER, 1_200), true));
        assertEquals(0, tank.amountMb());
        assertEquals(1_000, tank.insert(new FluidVolume(StarterFluids.WATER, 1_200), false));
        assertEquals(1_000, tank.amountMb());
        assertEquals(0, tank.insert(new FluidVolume(StarterFluids.STEAM, 1), false));

        assertEquals(600, tank.extract(StarterFluids.WATER, 600, true));
        assertEquals(1_000, tank.amountMb());
        assertEquals(600, tank.extract(StarterFluids.WATER, 600, false));
        assertEquals(400, tank.amountMb());
        assertEquals(400, tank.extract(StarterFluids.WATER, 800, false));
        assertEquals(Optional.empty(), tank.contents());
    }

    @Test
    void versionedSnapshotRoundTripsAndRejectsInvalidState() {
        SingleFluidTank original = new SingleFluidTank(4_800);
        original.insert(new FluidVolume(StarterFluids.STEAM, 3_200), false);

        SingleFluidTank restored = new SingleFluidTank(4_800);
        restored.restore(original.snapshot());
        assertEquals(original.snapshot(), restored.snapshot());

        assertThrows(
            IllegalArgumentException.class,
            () -> restored.restore(new FluidTankSnapshot(2, Optional.empty()))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new SingleFluidTank(100).restore(
                FluidTankSnapshot.of(new FluidVolume(StarterFluids.STEAM, 101))
            )
        );
    }

    @Test
    void invalidQuantitiesFailClosed() {
        assertThrows(IllegalArgumentException.class, () -> new SingleFluidTank(0));
        assertThrows(
            IllegalArgumentException.class,
            () -> new FluidVolume(StarterFluids.WATER, 0)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new SingleFluidTank(100).extract(StarterFluids.WATER, -1, false)
        );
    }
}
