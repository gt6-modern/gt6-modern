// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import static org.gt6modern.neoforge.transport.B04FluidPipeGasLeakRuntimeTest.pipe;
import static org.gt6modern.neoforge.transport.B04FluidPipeRemovalGameTests.water;

class B04FluidPipeRemovalRuntimeTest {
    @Test void namedRemainderDepositsOnceWithoutTransferInflation() {
        var runtime=pipe(26005,()->{}); var pool=new EnderGarbageFluidPool();
        for(int i=0;i<4;i++) {
            var fluid=water(i+1,"removal-unit-"+i);
            assertEquals(i+1,runtime.tanks[i].fill(fluid,FluidAction.EXECUTE));
            assertEquals(i+1,runtime.recoverRemovalRemainder(i,pool,()->true));
            assertEquals(0,runtime.recoverRemovalRemainder(i,pool,()->true));
            assertTrue(FluidStack.isSameFluidSameComponents(fluid,pool.getFluidInTank(i)));
            assertEquals(i+1,pool.getQuantityInTank(i));
        }
        assertEquals(0,runtime.progressReading().value());
    }
    @Test void rejectedHelperRestoresExactDebitButDoesNotClaimRemovalCancellation() {
        var runtime=pipe(26000,()->{}); var pool=new EnderGarbageFluidPool();
        var fluid=water(37,"rejected-removal-helper"); runtime.tanks[0].fill(fluid,FluidAction.EXECUTE);
        try(var owned=pool.openFunnel(()->true)) {
            assertNotNull(owned);
            assertEquals(0,runtime.recoverRemovalRemainder(0,pool,()->true));
            assertEquals(37,runtime.tanks[0].storedAmount());
            assertTrue(FluidStack.isSameFluidSameComponents(fluid,runtime.tanks[0].getFluidInTank(0)));
            assertEquals(0,pool.getTanks());
        }
        assertEquals(0,runtime.recoverRemovalRemainder(0,pool,()->false));
        assertEquals(37,runtime.recoverRemovalRemainder(0,pool,()->true));
        assertEquals(37,pool.getQuantityInTank(0));
    }
    @Test void realLongCapacitySlicesAndExistingSaturationSurvivePoolSaveLoad() {
        var entry=CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE).stream()
            .max(java.util.Comparator.comparingLong(TransportCatalogEntry::capacity)).orElseThrow();
        assertEquals(24_000_000_000L,entry.capacity());
        var runtime=pipe(entry.legacyId(),()->{}); var pool=new EnderGarbageFluidPool();
        var fluid=water(Integer.MAX_VALUE,"long-removal");
        for(int i=0;i<3;i++) assertEquals(Integer.MAX_VALUE,runtime.tanks[0].fill(fluid,FluidAction.EXECUTE));
        long total=3L*Integer.MAX_VALUE;
        assertEquals(total,runtime.recoverRemovalRemainder(0,pool,()->true));
        assertEquals(total,pool.getQuantityInTank(0));
        var registries=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var loaded=EnderGarbageFluidPool.load(pool.save(new CompoundTag(),registries),registries);
        assertEquals(total,loaded.getQuantityInTank(0));
        assertTrue(FluidStack.isSameFluidSameComponents(fluid,loaded.getFluidInTank(0)));
        loaded.deposit(fluid,Long.MAX_VALUE);
        runtime.tanks[0].fill(fluid.copyWithAmount(9),FluidAction.EXECUTE);
        assertEquals(9,runtime.recoverRemovalRemainder(0,loaded,()->true));
        assertEquals(Long.MAX_VALUE,loaded.getQuantityInTank(0));
        assertEquals(0,runtime.tanks[0].storedAmount());
    }
}
