// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FluidTankTransactionTest {
    @Test
    void exactMultiTankCommitConservesFluid() {
        SingleFluidTank input = tank(1_000, StarterFluids.STEAM, 400);
        SingleFluidTank output = new SingleFluidTank(100);

        assertTrue(new FluidTankTransaction()
            .drain(input, StarterFluids.STEAM, 200)
            .fill(output, new FluidVolume(StarterFluids.DISTILLED_WATER, 1))
            .commit());
        assertEquals(200, input.amountMb());
        assertEquals(1, output.amountMb());
    }

    @Test
    void laterFailureRollsEveryTankBackExactly() {
        SingleFluidTank input = tank(1_000, StarterFluids.STEAM, 400);
        SingleFluidTank blocked = tank(1, StarterFluids.DISTILLED_WATER, 1);
        FluidTankSnapshot inputBefore = input.snapshot();
        FluidTankSnapshot outputBefore = blocked.snapshot();

        assertFalse(new FluidTankTransaction()
            .drain(input, StarterFluids.STEAM, 200)
            .fill(blocked, new FluidVolume(StarterFluids.DISTILLED_WATER, 1))
            .commit());
        assertEquals(inputBefore, input.snapshot());
        assertEquals(outputBefore, blocked.snapshot());
    }

    private static SingleFluidTank tank(long capacity, FluidId fluidId, long amount) {
        SingleFluidTank tank = new SingleFluidTank(capacity);
        tank.insert(new FluidVolume(fluidId, amount), false);
        return tank;
    }
}
