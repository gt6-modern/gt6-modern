// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

class PressureValveCoverHostContractTest {
    @Test void onlyTheActualSingleChannelCatalogPipesQualify() {
        int singles = 0, multiple = 0;
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            var block = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            var owner = new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            boolean expected = entry.kind() == TransportKind.FLUID_PIPE && entry.channelCount() == 1;
            assertEquals(expected, PressureValveCoverHosts.supports(owner), entry.id().toString());
            if (expected) singles++;
            if (entry.kind() == TransportKind.FLUID_PIPE && entry.channelCount() != 1) multiple++;
        }
        assertTrue(singles > 0); assertTrue(multiple > 0); assertEquals(280, singles + multiple);
    }
    @Test void bronzeQualifiesButMachinesStorageAndNullDoNot() {
        assertTrue(PressureValveCoverHosts.supports(new BronzeFluidPipeBlockEntity(BlockPos.ZERO,
            Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState())));
        for (String id : new String[]{"gt6modern:machine/basic_processing/20351", "gt6modern:machine/boiler_tank/1202",
                "gt6modern:machine/storage_item/7300183", "gt6modern:machine/multiblock_processor/17000"})
            assertFalse(PressureValveCoverHosts.supports(VentCoverHostContractTest.machine(id)), id);
        assertFalse(PressureValveCoverHosts.supports(null));
    }
}
