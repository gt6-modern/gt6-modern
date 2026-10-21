// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.neoforge.machine.SteamTurbineBlock;
import org.gt6modern.neoforge.machine.SteamTurbineBlockEntity;
import org.junit.jupiter.api.Test;

class SteamTurbineRegistrationTest {
    private static final Set<Integer> IDS=Set.of(1512,1515,1518,1522,1525,1527,1528,1529,1530,1531,1535,1538,1540,1545,1548);
    @Test void dedicatedTypeHasExactlyFifteenSourceIdentitiesAndEveryFacingCreatesDedicatedOwner() {
        int found=0;
        for (var entry:Gt6Blocks.machineBlocks().entrySet()) {
            var block=entry.getValue().get();
            if (block instanceof SteamTurbineBlock turbine) {
                found++; assertTrue(IDS.contains(turbine.entry().legacyId()));
                assertTrue(Gt6BlockEntities.STEAM_TURBINE.get().isValid(block.defaultBlockState()));
                for (Direction face:Direction.values()) {
                    var state=block.defaultBlockState().setValue(BlockStateProperties.FACING,face);
                    assertSame(Gt6BlockEntities.STEAM_TURBINE.get(),
                        assertInstanceOf(SteamTurbineBlockEntity.class,turbine.newBlockEntity(BlockPos.ZERO,state)).getType());
                }
            } else assertFalse(Gt6BlockEntities.STEAM_TURBINE.get().isValid(block.defaultBlockState()));
        }
        assertEquals(15,found);
        for (int id:IDS) assertInstanceOf(SteamTurbineBlock.class,Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/energy_converter/"+id)).get());
    }
}
