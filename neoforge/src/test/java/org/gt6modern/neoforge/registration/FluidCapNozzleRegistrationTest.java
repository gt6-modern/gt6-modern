// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.FluidCapNozzleDefinition;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.machine.FluidCapNozzleBlock;
import org.junit.jupiter.api.Test;

class FluidCapNozzleRegistrationTest {
    private static final Set<Integer> IDS = Set.of(32058, 32059, 32060, 32061, 32062, 32082);

    @Test
    void exactlySixCatalogRowsUseDedicatedCapNozzlesOutsideTheGenericPlaceableType() {
        var rows = MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> IDS.contains(entry.legacyId())).toList();
        assertEquals(IDS, rows.stream().map(entry -> entry.legacyId()).collect(Collectors.toSet()));
        assertEquals(Set.of(MachineFamily.PLACEABLE),
            rows.stream().map(entry -> entry.family()).collect(Collectors.toSet()));
        var genericPlaceable = Gt6BlockEntities.familyType(MachineFamily.PLACEABLE);

        for (var entry : rows) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            FluidCapNozzleBlock block = assertInstanceOf(
                FluidCapNozzleBlock.class, Gt6Blocks.machineBlocks().get(id).get()
            );
            assertEquals(entry.id(), block.machineId());
            assertEquals(FluidCapNozzleDefinition.forLegacyId(entry.legacyId()), block.definition());
            assertFalse(genericPlaceable.isValid(block.defaultBlockState()));
        }
    }

    @Test
    void noOtherCatalogRowIsClassifiedAsACapNozzle() {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            assertEquals(IDS.contains(entry.legacyId()), Gt6Blocks.isFluidCapNozzle(entry));
        }
    }
}
