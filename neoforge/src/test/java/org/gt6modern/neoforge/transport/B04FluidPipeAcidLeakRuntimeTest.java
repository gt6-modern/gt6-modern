// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import static org.gt6modern.neoforge.transport.B04FluidPipeGasLeakRuntimeTest.pipe;

class B04FluidPipeAcidLeakRuntimeTest {
    static FluidStack acid(String id,int amount,String name) {
        var stack=new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:"+id)).get(),amount);
        stack.set(DataComponents.CUSTOM_NAME,Component.literal(name));return stack;
    }
    @Test void acidAdmissionAndOrderedCapsForRealFluidsAndChannels() {
        for(int id:new int[]{26003,26005,26006,26040,26300}) for(int amount:new int[]{1,8,9,16,24,90})
            for(String fluid:new String[]{"sulfuric_acid","carbon_trioxide"}) {
                var pipe=pipe(id,()->{});var pool=new EnderGarbageFluidPool();
                for(int i=0;i<pipe.tanks.length;i++) assertEquals(amount,pipe.fluidHandler(null).fill(acid(fluid,amount,"acid-"+i),FluidAction.EXECUTE));
                long total=0;
                for(int i=0;i<pipe.tanks.length;i++) {
                    var initial=pipe.tanks[i].getFluidInTank(0).copy();
                    int gas=fluid.equals("carbon_trioxide")&&!pipe.definition().hasFlag("GAS_PROOF")?Math.min(8,amount):0;
                    int chemical=pipe.definition().hasFlag("ACID_PROOF")?0:Math.min(16,amount-gas);
                    assertEquals(gas,pipe.leakGasChannel(i,pool,()->true));
                    assertEquals(pipe.definition().hasFlag("ACID_PROOF")?-1:chemical,pipe.leakAcidChannel(i,initial,pool,()->true));
                    assertEquals(amount-gas-chemical,pipe.storedAmount(i));
                    assertEquals(gas+chemical,B04FluidPipeGasLeakGameTests.quantity(pool,initial));
                    total+=gas+chemical;
                }
                assertEquals(total,pipe.progressReading().value());
            }
    }
    @Test void rejectedPoolRestoresExactAcidAndZeroRemainderIsDistinct() {
        var pipe=pipe(26003,()->{});var pool=new EnderGarbageFluidPool();var stack=acid("carbon_trioxide",8,"rollback");
        pipe.fluidHandler(null).fill(stack,FluidAction.EXECUTE);
        try(var held=pool.openFunnel(()->true)) {
            assertEquals(-1,pipe.leakAcidChannel(0,stack,pool,()->true));
            assertEquals(8,pipe.storedAmount(0));assertEquals(0,pipe.progressReading().value());
            assertTrue(FluidStack.isSameFluidSameComponents(stack,pipe.tanks[0].getFluidInTank(0)));
        }
        assertEquals(8,pipe.leakGasChannel(0,pool,()->true));
        assertEquals(0,pipe.leakAcidChannel(0,stack,pool,()->true));
        assertEquals(8,pipe.progressReading().value());
    }
}
