// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import java.util.concurrent.atomic.AtomicBoolean;

class B04FluidPipeGasLeakRuntimeTest {
    static FluidStack gas(int amount, String name) {
        var stack = new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:uranium_hexafluoride")).get(), amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }
    static CatalogFluidPipeRuntime pipe(int id, Runnable changed) {
        return new CatalogFluidPipeRuntime(CompleteTransportCatalog.loadDefault().byLegacyId(id).orElseThrow(),
            new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {}), changed, () -> false);
    }
    @Test void boundedLeakPreservesComponentsAndShortRemainder() {
        var pipe = pipe(26000, () -> {}); var pool = new EnderGarbageFluidPool();
        var gas = gas(11, "bounded");
        assertEquals(11, pipe.tanks[0].fill(gas, FluidAction.EXECUTE));
        assertEquals(8, pipe.leakGasChannel(0, pool, () -> true));
        assertEquals(3, pipe.tanks[0].storedAmount());
        assertEquals(8, pool.getQuantityInTank(0));
        assertTrue(FluidStack.isSameFluidSameComponents(gas, pool.getFluidInTank(0)));
        assertEquals(3, pipe.leakGasChannel(0, pool, () -> true));
        assertEquals(0, pipe.leakGasChannel(0, pool, () -> true));
        assertEquals(11, pool.getQuantityInTank(0));
        assertEquals(11, pipe.progressReading().value());
    }
    @Test void poolRejectionRollsBackExactSourceAndAllowsRetry() {
        var pipe = pipe(26000, () -> {}); var pool = new EnderGarbageFluidPool();
        var gas = gas(12, "reject"); pipe.tanks[0].fill(gas, FluidAction.EXECUTE);
        try (var occupied = pool.openFunnel(() -> true)) {
            assertEquals(0, pipe.leakGasChannel(0, pool, () -> true));
            assertEquals(12, pipe.tanks[0].storedAmount());
            assertTrue(FluidStack.isSameFluidSameComponents(gas, pipe.tanks[0].getFluidInTank(0)));
            assertEquals(0, pool.getTanks());
            assertEquals(0, pipe.progressReading().value());
        }
        assertEquals(8, pipe.leakGasChannel(0, pool, () -> true));
    }
    @Test void invalidationDuringDebitRestoresAndProofPipeDoesNotLeak() {
        var current = new AtomicBoolean(true); var armed = new AtomicBoolean(false);
        var pipe = pipe(26000, () -> { if (armed.get()) current.set(false); });
        var pool = new EnderGarbageFluidPool();
        pipe.tanks[0].fill(gas(10, "stale"), FluidAction.EXECUTE); armed.set(true);
        assertEquals(0, pipe.leakGasChannel(0, pool, current::get));
        assertEquals(10, pipe.tanks[0].storedAmount()); assertEquals(0, pool.getTanks());
        var proof = pipe(26040, () -> {});
        assertEquals(10, proof.tanks[0].fill(gas(10, "tight"), FluidAction.EXECUTE));
        assertEquals(0, proof.leakGasChannel(0, pool, () -> true));
        assertEquals(10, proof.tanks[0].storedAmount());
    }
}
