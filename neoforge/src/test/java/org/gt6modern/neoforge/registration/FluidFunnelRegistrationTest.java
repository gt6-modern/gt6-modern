// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Direction;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.neoforge.machine.FluidFunnelBlock;
import org.junit.jupiter.api.Test;

class FluidFunnelRegistrationTest {
    private static final Set<Integer> IDS = Set.of(32081, 32723, 32724, 32725, 32726, 32727);

    @Test void exactRowsAreDedicatedFunnelsWithoutGenericBlockEntities() {
        var rows = MachineCatalog.loadDefault().entries().stream().filter(e -> IDS.contains(e.legacyId())).toList();
        assertEquals(IDS, rows.stream().map(e -> e.legacyId()).collect(java.util.stream.Collectors.toSet()));
        for (var entry : rows) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path());
            var block = assertInstanceOf(FluidFunnelBlock.class, Gt6Blocks.machineBlocks().get(id).get());
            assertEquals(entry.legacyId(), block.definition().legacyId());
            assertFalse(Gt6BlockEntities.familyType(entry.family()).isValid(block.defaultBlockState()));
        }
    }

    @Test void placementDirectionNeverPermitsTowardHostUp() {
        assertEquals(Direction.DOWN, FluidFunnelBlock.facingTowardHost(Direction.UP));
        assertEquals(Direction.SOUTH, FluidFunnelBlock.facingTowardHost(Direction.NORTH));
        assertEquals(Direction.WEST, FluidFunnelBlock.facingTowardHost(Direction.EAST));
        assertEquals(Direction.NORTH, FluidFunnelBlock.facingTowardHost(Direction.SOUTH));
        assertEquals(Direction.EAST, FluidFunnelBlock.facingTowardHost(Direction.WEST));
        assertEquals(null, FluidFunnelBlock.facingTowardHost(Direction.DOWN));
    }

    @Test void facingPropertyAllowsOnlyDownAndHorizontalDirections() {
        assertEquals(
            Set.of(Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST),
            Set.copyOf(FluidFunnelBlock.FACING.getPossibleValues())
        );
        assertFalse(FluidFunnelBlock.FACING.getPossibleValues().contains(Direction.UP));
    }
}
