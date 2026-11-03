// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import static org.gt6modern.neoforge.transport.B04FluidPipeGasLeakRuntimeTest.pipe;

class B04FluidPipePlasmaLeakRuntimeTest {
    static FluidStack plasma(String id, int amount, String name) {
        var stack = new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:" + id)).get(), amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }
    @Test void bothRegisteredPlasmasEnterEveryCatalogPipeWithoutSimulationMutation() {
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            if (entry.kind() != TransportKind.FLUID_PIPE) continue;
            for (var id : new String[]{"heliumplasma", "nitrogenplasma"}) {
                var runtime = pipe(entry.legacyId(), () -> {});
                var handler = runtime.fluidHandler(null);
                var stack = plasma(id, 1, "admission");
                assertTrue(handler.isFluidValid(0, stack), entry.id().toString());
                assertEquals(1, handler.fill(stack, FluidAction.SIMULATE));
                assertEquals(0, runtime.storedAmount(0));
                assertEquals(293, runtime.temperatureReading().value());
                assertEquals(0, runtime.progressReading().value());
                assertEquals(1, handler.fill(stack, FluidAction.EXECUTE));
                assertTrue(FluidStack.isSameFluidSameComponents(stack, handler.getFluidInTank(0)));
            }
        }
    }
    @Test void orderedCapsComponentsAndProofsAcrossAllChannelCounts() {
        for (int id : new int[]{26003, 26005, 26006, 26040, 26300}) {
            for (int amount : new int[]{1, 8, 9, 64, 72, 90}) {
                for (var fluid : new String[]{"heliumplasma", "nitrogenplasma"}) {
                    var runtime = pipe(id, () -> {});
                    var pool = new org.gt6modern.neoforge.machine.EnderGarbageFluidPool();
                    long total = 0;
                    for (int c = 0; c < runtime.tanks.length; c++) {
                        assertEquals(amount, runtime.fluidHandler(null).fill(plasma(fluid, amount, "channel-" + c), FluidAction.EXECUTE));
                    }
                    for (int c = 0; c < runtime.tanks.length; c++) {
                        var stack = plasma(fluid, amount, "channel-" + c);
                        var sample = runtime.tanks[c].getFluidInTank(0).copy();
                        int gas = runtime.definition().hasFlag("GAS_PROOF") ? 0 : Math.min(amount, 8);
                        int plasma = runtime.definition().hasFlag("PLASMA_PROOF") ? 0 : Math.min(amount-gas, 64);
                        assertEquals(gas, runtime.leakGasChannel(c, pool, () -> true));
                        assertEquals(runtime.definition().hasFlag("PLASMA_PROOF") ? -1 : plasma,
                            runtime.leakPlasmaChannel(c, sample, pool, () -> true));
                        assertEquals(amount-gas-plasma, runtime.storedAmount(c));
                        assertEquals(amount, sample.getAmount(), "initial sample is immutable across gas debit");
                        long deposited = B04FluidPipeGasLeakGameTests.quantity(pool, stack);
                        assertEquals(gas+plasma, deposited);
                        total += deposited;
                    }
                    assertEquals(total, runtime.progressReading().value());
                }
            }
        }
    }
    @Test void rejectedPlasmaDebitIsDistinctFromGasEmptiedZeroRemainder() {
        var runtime = pipe(26040, () -> {});
        var pool = new org.gt6modern.neoforge.machine.EnderGarbageFluidPool();
        var stack = plasma("nitrogenplasma", 90, "rejected");
        runtime.fluidHandler(null).fill(stack, FluidAction.EXECUTE);
        try (var owned = pool.openFunnel(() -> true)) {
            assertEquals(-1, runtime.leakPlasmaChannel(0, stack, pool, () -> true));
            assertEquals(90, runtime.storedAmount(0));
            assertEquals(0, runtime.progressReading().value());
            assertEquals(0, pool.getTanks());
            assertTrue(FluidStack.isSameFluidSameComponents(stack, runtime.tanks[0].getFluidInTank(0)));
        }
        assertEquals(64, runtime.leakPlasmaChannel(0, stack, pool, () -> true));
        assertEquals(26, runtime.leakPlasmaChannel(0, stack, pool, () -> true));
        assertEquals(0, runtime.leakPlasmaChannel(0, stack, pool, () -> true));
        assertEquals(90, runtime.progressReading().value());
        assertEquals(90, B04FluidPipeGasLeakGameTests.quantity(pool, stack));
        assertEquals(-1, runtime.leakPlasmaChannel(0, FluidStack.EMPTY, pool, () -> true));
        assertEquals(-1, runtime.leakPlasmaChannel(0, stack, pool, () -> false));
    }
    @Test void invalidationDuringPlasmaDebitRollsBackWithoutThroughput() {
        var current = new java.util.concurrent.atomic.AtomicBoolean(true);
        var armed = new java.util.concurrent.atomic.AtomicBoolean(false);
        var runtime = pipe(26040, () -> { if (armed.get()) current.set(false); });
        var pool = new org.gt6modern.neoforge.machine.EnderGarbageFluidPool();
        var stack = plasma("heliumplasma", 90, "invalidated");
        runtime.fluidHandler(null).fill(stack, FluidAction.EXECUTE);
        armed.set(true);
        assertEquals(-1, runtime.leakPlasmaChannel(0, stack, pool, current::get));
        assertEquals(90, runtime.storedAmount(0));
        assertEquals(0, runtime.progressReading().value());
        assertEquals(0, pool.getTanks());
        assertTrue(FluidStack.isSameFluidSameComponents(stack, runtime.tanks[0].getFluidInTank(0)));
    }
    @Test void ordinaryLiquidAndGasNeverEnterPlasmaBranch() {
        var runtime = pipe(26003, () -> {});
        var pool = new org.gt6modern.neoforge.machine.EnderGarbageFluidPool();
        var gas = B04FluidPipeGasLeakRuntimeTest.gas(90, "ordinary");
        runtime.fluidHandler(null).fill(gas, FluidAction.EXECUTE);
        assertEquals(-1, runtime.leakPlasmaChannel(0, gas, pool, () -> true));
        assertEquals(8, runtime.leakGasChannel(0, pool, () -> true));
        var water = new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 90);
        var liquid = pipe(26003, () -> {});
        liquid.fluidHandler(null).fill(water, FluidAction.EXECUTE);
        assertEquals(-1, liquid.leakPlasmaChannel(0, water, pool, () -> true));
        assertEquals(0, liquid.leakGasChannel(0, pool, () -> true));
        assertEquals(90, liquid.storedAmount(0));
    }
}
