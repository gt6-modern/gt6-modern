// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import static org.gt6modern.neoforge.transport.B04FluidPipeGasLeakRuntimeTest.pipe;

class B04FluidPipeOvertemperatureRuntimeTest {
    @Test void actualSteamAdmissionIsPureAcrossEveryCatalogPipe() {
        int count=0;
        for(var entry:CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE)) {
            var runtime=pipe(entry.legacyId(),()->{});
            var stack=new FluidStack(Gt6Fluids.STEAM.get(),8);
            assertEquals(8,runtime.fluidHandler(null).fill(stack,FluidAction.SIMULATE));
            assertEquals(0,runtime.storedAmount(0));
            assertEquals(293,runtime.temperatureReading().value());
            assertEquals(8,runtime.fluidHandler(null).fill(stack,FluidAction.EXECUTE));
            assertEquals(293,runtime.temperatureReading().value());
            assertEquals(entry.maximumTemperature(),runtime.temperatureReading().max());
            count++;
        }
        assertEquals(280,count);
    }
    @Test void ignitionProtectionUsesConcreteRegisteredClassesAndThreeWaterIdentities() {
        var names=new java.util.HashSet<String>();
        for(var block:BuiltInRegistries.BLOCK) {
            if(CatalogFluidPipeRuntime.ignitionProtected(block)) names.add(block.getClass().getSimpleName());
        }
        assertEquals(java.util.Set.of("SurfaceRockBlock","StoneLayerIndicatorRockBlock","NetherRackBlock",
            "SurfaceStickBlock","SapBagBlock","AdvancedButtonBlock","Gt6SaplingBlock",
            "BedrockIndicatorFlowerBlock","LiquidBlock"),names);
        assertEquals(3,Gt6Blocks.surfaceWaterBlocks().size());
        for(var block:Gt6Blocks.surfaceWaterBlocks().values()) assertTrue(CatalogFluidPipeRuntime.ignitionProtected(block.get()));
        assertFalse(CatalogFluidPipeRuntime.ignitionProtected(Blocks.WATER));
        assertFalse(CatalogFluidPipeRuntime.ignitionProtected(Blocks.LAVA));
        assertFalse(CatalogFluidPipeRuntime.ignitionProtected(Blocks.SHORT_GRASS));
    }
}
