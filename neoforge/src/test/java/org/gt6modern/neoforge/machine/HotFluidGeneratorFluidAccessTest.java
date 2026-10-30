// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.fluid.*;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class HotFluidGeneratorFluidAccessTest {
    @Test void detachedViewsDenyMutationAndKeepAsymmetricLongTankCapacity() {
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/9103")).get();
        var host=new HotFluidGeneratorBlockEntity(BlockPos.ZERO,block.defaultBlockState());
        host.generator.fill(new FluidVolume(FluidId.parse("minecraft:lava"),100),false);host.generator.tick();
        var before=host.state();var view=new HotFluidGeneratorFluidAccess(host,Direction.NORTH,false,false);
        assertEquals(2,view.getTanks());assertEquals(160,view.getTankCapacity(0));assertEquals(Integer.MAX_VALUE,view.getTankCapacity(1));
        assertThrows(IllegalArgumentException.class,()->view.getFluidInTank(2));
        assertEquals(0,view.fill(new FluidStack(Fluids.LAVA,10),FluidAction.EXECUTE));
        assertFalse(view.isFluidValid(0,new FluidStack(Fluids.LAVA,10)));
        assertTrue(view.getFluidInTank(0).isEmpty());assertTrue(view.drain(10,FluidAction.EXECUTE).isEmpty());
        assertTrue(view.drain(new FluidStack(Fluids.LAVA,10),FluidAction.EXECUTE).isEmpty());
        assertNull(host.fluidHandler(Direction.NORTH));assertNull(host.openFluidTapSource(Direction.NORTH));assertNull(host.openFluidFunnelTarget(Direction.NORTH));
        view.close();assertEquals(before,host.state());
        var large=new FluidVolume(FluidId.parse("minecraft:lava"),(long)Integer.MAX_VALUE+100);
        assertEquals(Integer.MAX_VALUE,HotFluidGeneratorFluidAccess.stack(large).getAmount());
    }
}
