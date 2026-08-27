// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.FluidNozzleDefinition;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.machine.FluidNozzleBlock;
import org.junit.jupiter.api.Test;

class FluidNozzleRegistrationTest {
    private static final Set<Integer> IDS = Set.of(32079, 32746, 32747, 32748, 32749, 32750);

    @Test
    void exactlySixCatalogRowsUseDedicatedNozzleBlocksOutsideTheGenericPlaceableType() {
        var rows = MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> IDS.contains(entry.legacyId()))
            .toList();
        assertEquals(IDS, rows.stream().map(entry -> entry.legacyId()).collect(Collectors.toSet()));
        assertEquals(Set.of(MachineFamily.PLACEABLE),
            rows.stream().map(entry -> entry.family()).collect(Collectors.toSet()));
        var genericPlaceable = Gt6BlockEntities.familyType(MachineFamily.PLACEABLE);

        for (var entry : rows) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            FluidNozzleBlock block = assertInstanceOf(
                FluidNozzleBlock.class, Gt6Blocks.machineBlocks().get(id).get()
            );
            assertSame(entry, MachineCatalog.loadDefault().getByLegacyId(entry.legacyId()).getFirst());
            assertEquals(FluidNozzleDefinition.forLegacyId(entry.legacyId()), block.definition());
            assertEquals(entry.id(), block.machineId());
            assertFalse(genericPlaceable.isValid(block.defaultBlockState()));
        }
    }

    @Test
    void noOtherCatalogRowIsClassifiedAsANozzle() {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            assertEquals(IDS.contains(entry.legacyId()), Gt6Blocks.isFluidNozzle(entry));
        }
    }
}
