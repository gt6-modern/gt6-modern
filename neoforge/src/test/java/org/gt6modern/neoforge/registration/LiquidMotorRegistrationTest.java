// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.neoforge.machine.LiquidMotorBlock;
import org.gt6modern.neoforge.machine.LiquidMotorBlockEntity;
import org.junit.jupiter.api.Test;

class LiquidMotorRegistrationTest {
    private static final Set<Integer> IDS=Set.of(9145,9146,9147,9148,9149,9197,9198,9199);
    @Test void dedicatedTypeHasExactlyEightSourceIdentitiesAndEveryFacingCreatesDedicatedOwner() {
        int found=0;
        for (var entry:Gt6Blocks.machineBlocks().entrySet()) {
            var block=entry.getValue().get();
            if (block instanceof LiquidMotorBlock turbine) {
                found++; assertTrue(IDS.contains(turbine.entry().legacyId()));
                assertTrue(Gt6BlockEntities.LIQUID_MOTOR.get().isValid(block.defaultBlockState()));
                for (Direction face:Direction.values()) {
                    var state=block.defaultBlockState().setValue(BlockStateProperties.FACING,face);
                    assertSame(Gt6BlockEntities.LIQUID_MOTOR.get(),
                        assertInstanceOf(LiquidMotorBlockEntity.class,turbine.newBlockEntity(BlockPos.ZERO,state)).getType());
                }
            } else assertFalse(Gt6BlockEntities.LIQUID_MOTOR.get().isValid(block.defaultBlockState()));
        }
        assertEquals(8,found);
        for (int id:IDS) assertInstanceOf(LiquidMotorBlock.class,Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get());
    }
}
