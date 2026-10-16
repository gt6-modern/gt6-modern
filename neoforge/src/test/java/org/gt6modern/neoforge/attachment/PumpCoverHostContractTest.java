// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

class PumpCoverHostContractTest {
    @Test void all280FluidDefinitionsAndNoOtherCatalogTransportArePumpHosts() {
        int count = 0;
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            var block = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            var host = new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            boolean fluid = entry.kind() == TransportKind.FLUID_PIPE;
            assertEquals(fluid, PumpCoverHosts.isFluidPipe(host), entry.id().toString());
            assertEquals(fluid, PumpCoverHosts.supports(host));
            if (fluid) { count++; assertNotNull(PumpCoverHosts.destination(host, Direction.NORTH)); }
            assertNull(PumpCoverHosts.destination(host, null));
        }
        assertEquals(280, count);
    }
    @Test void finiteActualMachineHostsDoNotAdmitItemStorageOrRelaysByGenericFluidGetter() {
        for (String id : new String[]{"gt6modern:machine/basic_processing/20351", "gt6modern:machine/boiler_tank/1202"}) {
            var host = machine(id); assertTrue(PumpCoverHosts.supports(host));
            assertNotNull(PumpCoverHosts.destination(host, Direction.NORTH));
            if (id.endsWith("1202")) {
                assertNull(PumpCoverHosts.destination(host, Direction.UP));
                assertTrue(host.fluidHandler(Direction.NORTH).drain(100, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).isEmpty());
            }
        }
        var storage = machine("gt6modern:machine/storage_item/7300183");
        assertFalse(PumpCoverHosts.supports(storage)); assertNull(PumpCoverHosts.destination(storage, Direction.NORTH));
    }
    @Test void realDrumIsNeighborOnlyAndExclusiveSessionHasNoPublicReverseFill() {
        var drum = PumpCoverRuntimeTest.drum(1000);
        assertFalse(PumpCoverHosts.supports(drum));
        assertNull(PumpCoverHosts.source(drum, null));
        try (var source = PumpCoverHosts.source(drum, Direction.NORTH)) {
            assertNotNull(source);
            assertNull(PumpCoverHosts.source(drum, Direction.EAST));
            assertEquals(0, drum.fluidHandler(Direction.NORTH).fill(new net.neoforged.neoforge.fluids.FluidStack(
                net.minecraft.world.level.material.Fluids.WATER, 1), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE));
        }
        try (var source = PumpCoverHosts.source(drum, Direction.NORTH)) { assertNotNull(source); }
    }
    private static MachineBlockEntity machine(String id) {
        return new MachineBlockEntity(BlockPos.ZERO, Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id)).get().defaultBlockState(),
            org.gt6modern.core.registry.NamespacedId.parse(id));
    }
}
