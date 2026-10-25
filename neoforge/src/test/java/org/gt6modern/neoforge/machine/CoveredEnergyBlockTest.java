// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CoveredEnergyBlockTest {
    @Test void commonCoverBridgeRetainsEveryConcreteOwnerAndDefaultState() {
        int converters = 0, turbines = 0, boxes = 0;
        for (var supplier : Gt6Blocks.machineBlocks().values()) {
            var block = supplier.get();
            if (block instanceof EnergyConverterBlock converter) {
                assertInstanceOf(CoveredEnergyBlock.class, converter);
                assertEquals(Direction.NORTH, converter.defaultBlockState().getValue(BlockStateProperties.FACING));
                assertInstanceOf(EnergyConverterBlockEntity.class, converter.newBlockEntity(BlockPos.ZERO, converter.defaultBlockState())); converters++;
            } else if (block instanceof SteamTurbineBlock turbine) {
                assertInstanceOf(CoveredEnergyBlock.class, turbine);
                assertEquals(Direction.UP, turbine.defaultBlockState().getValue(BlockStateProperties.FACING));
                assertEquals(MachineVisualState.IDLE, turbine.defaultBlockState().getValue(MachineBlock.VISUAL_STATE));
                assertInstanceOf(SteamTurbineBlockEntity.class, turbine.newBlockEntity(BlockPos.ZERO, turbine.defaultBlockState())); turbines++;
            } else if (block instanceof CustomGearboxBlock gearbox) {
                assertFalse(gearbox.defaultBlockState().hasProperty(BlockStateProperties.FACING));
                assertInstanceOf(CustomGearboxBlockEntity.class, gearbox.newBlockEntity(BlockPos.ZERO, gearbox.defaultBlockState())); boxes++;
            }
        }
        assertTrue(converters > 0); assertEquals(15, turbines); assertEquals(13, boxes);
    }
}
