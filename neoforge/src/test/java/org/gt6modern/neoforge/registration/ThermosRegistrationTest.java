// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.machine.ThermosBlock;
import org.gt6modern.neoforge.machine.ThermosBlockEntity;
import org.junit.jupiter.api.Test;

class ThermosRegistrationTest {
    private static final ResourceLocation ID =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32737");

    @Test
    void thermosIsDedicatedAluminiumCatalogBlockWithItsOwnBlockEntity() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().entries().stream()
            .filter(candidate -> candidate.id().toString().equals(ID.toString()))
            .findFirst().orElseThrow();
        assertEquals(32737, entry.legacyId());
        assertEquals("gt6modern:aluminium", entry.materialId());
        assertTrue(Gt6Blocks.isThermos(entry));
        assertInstanceOf(ThermosBlock.class, Gt6Blocks.machineBlocks().get(ID).get());
        assertEquals(Gt6BlockEntities.THERMOS.get(),
            new ThermosBlockEntity(net.minecraft.core.BlockPos.ZERO,
                Gt6Blocks.machineBlocks().get(ID).get().defaultBlockState()).getType());
        assertEquals(1, Gt6Blocks.thermosBlocks().size());
        assertFalse(Gt6Blocks.machineBlocks().values().stream()
            .map(java.util.function.Supplier::get)
            .filter(block -> !(block instanceof ThermosBlock))
            .anyMatch(Gt6Blocks.thermosBlocks()::contains));
    }
}
