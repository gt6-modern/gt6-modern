// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FluidTankTransaction}'s guards and spent-transaction semantics,
 * which the two commit/rollback tests do not exercise. */
class FluidTankTransactionGuardsTest {
    private static SingleFluidTank tank(long capacity, FluidId fluidId, long amount) {
        SingleFluidTank tank = new SingleFluidTank(capacity);
        tank.insert(new FluidVolume(fluidId, amount), false);
        return tank;
    }

    @Test
    void invalidStagesAreRejectedBeforeCommit() {
        SingleFluidTank tank = tank(1_000, StarterFluids.STEAM, 100);
        var transaction = new FluidTankTransaction();
        assertThrows(IllegalArgumentException.class, () -> transaction.drain(tank, StarterFluids.STEAM, 0));
        assertThrows(IllegalArgumentException.class, () -> transaction.drain(tank, StarterFluids.STEAM, -5));
        assertThrows(NullPointerException.class, () -> transaction.drain(null, StarterFluids.STEAM, 1));
        assertThrows(NullPointerException.class, () -> transaction.drain(tank, null, 1));
        assertThrows(NullPointerException.class,
                () -> transaction.fill(null, new FluidVolume(StarterFluids.STEAM, 1)));
        assertThrows(NullPointerException.class, () -> transaction.fill(tank, null));
        assertTrue(transaction.commit(), "the rejected stages left nothing to apply");
        assertEquals(100, tank.amountMb());
    }

    @Test
    void emptyTransactionCommitsAndASpentOneIsANoOp() {
        assertTrue(new FluidTankTransaction().commit());
        SingleFluidTank tank = tank(1_000, StarterFluids.STEAM, 400);
        var transaction = new FluidTankTransaction().drain(tank, StarterFluids.STEAM, 200);
        assertTrue(transaction.commit());
        assertEquals(200, tank.amountMb());
        assertTrue(transaction.commit(), "a spent transaction is a no-op that reports success");
        assertEquals(200, tank.amountMb(), "the second commit must not drain again");
    }

    @Test
    void sameTankAcrossStepsRollsBackToThePreTransactionSnapshot() {
        SingleFluidTank tank = tank(1_000, StarterFluids.STEAM, 500);
        FluidTankSnapshot before = tank.snapshot();
        assertFalse(new FluidTankTransaction()
                .drain(tank, StarterFluids.STEAM, 300)
                .fill(tank, new FluidVolume(StarterFluids.STEAM, 900))
                .commit(), "the fill exceeds the remaining capacity after the staged drain");
        assertEquals(before, tank.snapshot(), "the earlier drain on the same tank is rolled back too");
    }

    @Test
    void sameTankDrainThenFillCommitsBothSteps() {
        SingleFluidTank tank = tank(1_000, StarterFluids.STEAM, 500);
        assertTrue(new FluidTankTransaction()
                .drain(tank, StarterFluids.STEAM, 500)
                .fill(tank, new FluidVolume(StarterFluids.DISTILLED_WATER, 200))
                .commit(), "the tank is empty after the drain, so the new fluid is accepted");
        assertEquals(200, tank.amountMb());
        assertEquals(StarterFluids.DISTILLED_WATER, tank.contents().orElseThrow().fluidId());
    }

    @Test
    void failedDrainRollsBackAnEarlierFill() {
        SingleFluidTank source = tank(1_000, StarterFluids.DISTILLED_WATER, 10);
        SingleFluidTank sink = new SingleFluidTank(1_000);
        FluidTankSnapshot sourceBefore = source.snapshot();
        FluidTankSnapshot sinkBefore = sink.snapshot();
        assertFalse(new FluidTankTransaction()
                .fill(sink, new FluidVolume(StarterFluids.DISTILLED_WATER, 5))
                .drain(source, StarterFluids.DISTILLED_WATER, 50)
                .commit());
        assertEquals(sourceBefore, source.snapshot());
        assertEquals(sinkBefore, sink.snapshot());
    }
}
