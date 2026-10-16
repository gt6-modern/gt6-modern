// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

class VentCoverHostContractTest {
    @Test void all280CatalogFluidPipesAndNoOtherTransportKindAreFiniteHosts() {
        int count = 0;
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            var block = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            var host = new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            assertEquals(entry.kind() == TransportKind.FLUID_PIPE, VentCoverHosts.supports(host), entry.id().toString());
            if (VentCoverHosts.supports(host)) count++;
        }
        assertEquals(280, count);
    }

    @Test void bronzeAndOrdinaryProcessingAreSupportedButBoilerStorageAndMultiblockAreNot() {
        var bronze = new BronzeFluidPipeBlockEntity(BlockPos.ZERO, Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState());
        assertTrue(VentCoverHosts.supports(bronze));
        assertTrue(VentCoverHosts.supports(machine("gt6modern:machine/basic_processing/20351")));
        for (String id : new String[]{"gt6modern:machine/boiler_tank/1202",
                "gt6modern:machine/storage_item/7300183", "gt6modern:machine/multiblock_processor/17000"}) {
            assertFalse(VentCoverHosts.supports(machine(id)), id);
        }
        assertFalse(VentCoverHosts.supports(null));
    }

    static MachineBlockEntity machine(String id) {
        return new MachineBlockEntity(BlockPos.ZERO,
            Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id)).get().defaultBlockState(), NamespacedId.parse(id));
    }
}
