// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.fluid.*;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;

class LiquidMotorFluidAccessTest {
    @Test void detachedOwnerNeverExposesOrMutatesTanksThroughRetainedViews() {
        var owner=LiquidMotorBlockEntityTest.owner(9147);
        owner.motor.fill(new FluidVolume(FluidId.gt6Modern("diesel"),100),false);owner.motor.tick();var before=owner.state();
        var view=new LiquidMotorFluidAccess(owner,Direction.NORTH,false,false);
        assertEquals(2,view.getTanks());assertEquals(160,view.getTankCapacity(0));
        assertThrows(IllegalArgumentException.class,()->view.getTankCapacity(2));
        var fuel=new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("diesel")).get(),10);
        assertEquals(0,view.fill(fuel,FluidAction.EXECUTE));assertFalse(view.isFluidValid(0,fuel));
        assertTrue(view.getFluidInTank(0).isEmpty());assertTrue(view.drain(100,FluidAction.EXECUTE).isEmpty());
        assertTrue(view.drain(fuel,FluidAction.EXECUTE).isEmpty());
        assertNull(owner.fluidHandler(Direction.NORTH));assertNull(owner.openFluidTapSource(Direction.NORTH));
        assertNull(owner.openFluidFunnelTarget(Direction.NORTH));assertEquals(before,owner.state());
    }
}
