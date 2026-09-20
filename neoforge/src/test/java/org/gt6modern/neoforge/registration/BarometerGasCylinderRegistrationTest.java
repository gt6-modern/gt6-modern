// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.machine.BarometerGasCylinderBlock;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.junit.jupiter.api.Test;

class BarometerGasCylinderRegistrationTest {
    @Test
    void exactlyFourFluidTankRowsUseTheDedicatedBlockAndEntityType() {
        Set<Integer> legacyIds = Set.of(32055, 32056, 32057, 32078);
        var rows = MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> legacyIds.contains(entry.legacyId())).toList();
        assertEquals(legacyIds, rows.stream().map(entry -> entry.legacyId())
            .collect(java.util.stream.Collectors.toSet()));
        assertTrue(rows.stream().allMatch(entry -> entry.family() == MachineFamily.FLUID_TANK));

        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (entry.family() != MachineFamily.FLUID_TANK) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            var block = Gt6Blocks.machineBlocks().get(id).get();
            if (legacyIds.contains(entry.legacyId())) {
                assertTrue(Gt6Blocks.isBarometerGasCylinder(entry));
                assertInstanceOf(BarometerGasCylinderBlock.class, block);
                assertTrue(Gt6BlockEntities.BAROMETER_GAS_CYLINDER.get()
                    .isValid(block.defaultBlockState()));
                assertNull(Gt6BlockEntities.familyType(MachineFamily.FLUID_TANK));
            } else if (!Gt6Blocks.isMeasuringPot(entry) && !Gt6Blocks.isPorcelainCup(entry)
                    && !Gt6Blocks.isCeramicJug(entry) && !Gt6Blocks.isThermos(entry)
                    && !Gt6Blocks.isBronzeDrum(entry) && !Gt6Blocks.isCatalogFluidStorage(entry)
                    && entry.legacyId() != 10061) {
                assertInstanceOf(MachineBlock.class, block);
                assertFalse(Gt6BlockEntities.BAROMETER_GAS_CYLINDER.get()
                    .isValid(block.defaultBlockState()));
            }
        }
        assertEquals(4, Gt6Blocks.barometerGasCylinderBlocks().size());
    }
}
