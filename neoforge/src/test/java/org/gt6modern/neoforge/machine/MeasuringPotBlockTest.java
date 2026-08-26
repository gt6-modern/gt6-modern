// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.ItemInteractionResult;
import org.junit.jupiter.api.Test;

class MeasuringPotBlockTest {
    @Test
    void heldFluidTransferExecutesOnlyOnTheServer() {
        AtomicInteger executions = new AtomicInteger();
        assertEquals(
            ItemInteractionResult.SUCCESS,
            MeasuringPotBlock.heldFluidInteraction(true, () -> {
                executions.incrementAndGet();
                return true;
            })
        );
        assertEquals(0, executions.get(), "client must not execute a fluid handler transfer");
        MeasuringPotBlock.heldFluidInteraction(false, () -> {
            executions.incrementAndGet();
            return true;
        });
        assertEquals(1, executions.get());
    }
}
