// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

class DrainCoverHostContractTest {
    @Test void allAndOnlyTheActualCatalogFluidPipesAreFiniteHosts() {
        int count = 0;
        for (var entry : CompleteTransportCatalog.loadDefault().entries()) {
            var block = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            var pipe = new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            boolean expected = entry.kind() == TransportKind.FLUID_PIPE;
            assertEquals(expected, DrainCoverHosts.supports(pipe), entry.id().toString());
            if (expected) count++;
        }
        assertEquals(280, count);
    }
    @Test void bronzeOnlyOutsideCatalogNoBroaderPumpOrVentHostLeakage() {
        assertTrue(DrainCoverHosts.supports(bronze()));
        for (String id : new String[]{"gt6modern:machine/basic_processing/20351", "gt6modern:machine/boiler_tank/1202",
                "gt6modern:machine/storage_item/7300183", "gt6modern:machine/multiblock_processor/17000"})
            assertFalse(DrainCoverHosts.supports(VentCoverHostContractTest.machine(id)), id);
        assertFalse(DrainCoverHosts.supports(null));
    }
    @Test void unboundRemovedAndBareOwnersCannotOpenCreditThroughEitherPath() {
        var owner = bronze();
        for (Direction face : Direction.values()) {
            assertFalse(DrainCoverHosts.hasDrain(owner, face));
            assertNull(DrainCoverHosts.openTarget(owner, face, face));
            assertNull(DrainCoverHosts.openTarget(owner, face, null));
        }
        owner.setRemoved();
        assertNull(DrainCoverHosts.openTarget(owner, Direction.UP, null));
        owner.clearRemoved();
        assertNull(DrainCoverHosts.openTarget(owner, Direction.UP, null));
    }
    static BronzeFluidPipeBlockEntity bronze() {
        return new BronzeFluidPipeBlockEntity(BlockPos.ZERO, Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState());
    }
}
