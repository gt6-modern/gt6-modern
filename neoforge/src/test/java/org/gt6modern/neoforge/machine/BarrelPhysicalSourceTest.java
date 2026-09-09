// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class BarrelPhysicalSourceTest {
    @Test void endpointAlsoPreservesItsSourceSixteenHardnessAndResistance() {
        var endpoint = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/10061")).get();
        assertAll(() -> assertEquals(16.0F, endpoint.defaultBlockState().getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)),
            () -> assertEquals(16.0F, endpoint.getExplosionResistance()));
    }
    private static List<MachineCatalogEntry> entries() {
        var entries = MachineCatalog.loadDefault().entries().stream().filter(Gt6Blocks::isCatalogFluidStorage)
            .filter(entry -> entry.legacyClass().startsWith("MultiTileEntityBarrel")).toList();
        assertEquals(33, entries.size(), "36 source barrels minus three existing specialized drums");
        return entries;
    }
    @Test void replacingGenericShellPreservesAllThirtyThreeSourceHardnessValues() {
        // Loader_MultiTileEntities2136-2171: hardness1, already retained by MachineCatalog.
        assertAll(entries().stream().map(entry -> () -> {
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            assertEquals(Float.parseFloat(entry.hardness().replace("F", "")),
                block.defaultBlockState().getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), entry.legacyId() + " hardness");
        }));
    }
    @Test void replacingGenericShellPreservesAllThirtyThreeSourceExplosionValues() {
        assertAll(entries().stream().map(entry -> () -> {
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            assertEquals(Float.parseFloat(entry.resistance().replace("F", "")), block.getExplosionResistance(), entry.legacyId() + " resistance");
        }));
    }
}
