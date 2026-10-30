// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.neoforge.machine.HotFluidGeneratorBlock;
import org.gt6modern.neoforge.machine.HotFluidGeneratorBlockEntity;
import org.junit.jupiter.api.Test;

class HotFluidGeneratorRegistrationTest {
    @Test void exactlyEightHotIdentitiesOwnDedicatedTypeWithSchemaValidVerticalStates() {
        Set<Integer> expected = Set.of(9103, 9107, 9108, 9109, 9153, 9157, 9158, 9159);
        var actual = new java.util.HashSet<Integer>();
        for (var supplier : Gt6Blocks.machineBlocks().values()) {
            var block = supplier.get();
            boolean dedicated = block instanceof HotFluidGeneratorBlock;
            assertEquals(dedicated, Gt6BlockEntities.HOT_FLUID_GENERATOR.get().isValid(block.defaultBlockState()));
            if (!dedicated) continue;
            var hot = (HotFluidGeneratorBlock) block;
            assertTrue(actual.add(hot.entry().legacyId()));
            // The generated provider emits UP too; schema validity does not grant operational permission.
            for (Direction side : Direction.values()) {
                var state = block.defaultBlockState().setValue(BlockStateProperties.FACING, side);
                var host = assertInstanceOf(HotFluidGeneratorBlockEntity.class, hot.newBlockEntity(BlockPos.ZERO, state));
                assertSame(Gt6BlockEntities.HOT_FLUID_GENERATOR.get(), host.getType());
                assertInstanceOf(HotFluidGeneratorBlockEntity.class,
                    Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.BURNING_BOX_GENERATOR)
                        .create(BlockPos.ZERO, state));
                assertEquals(0, host.state().energy());
                assertFalse(host.supportsMachineControl());
            }
        }
        assertEquals(expected, actual);
        for (int id : expected) assertInstanceOf(HotFluidGeneratorBlock.class, Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/" + id)).get());
    }
}
