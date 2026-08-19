// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.fluid.VersionedFluidTank;
import org.junit.jupiter.api.Test;

class FluidPipeTransferControllerTest {
    @Test
    void twoPipeTargetsEqualizeWithoutDuplication() {
        VersionedFluidTank source = tank(900);
        VersionedFluidTank first = tank(0);
        VersionedFluidTank second = tank(0);

        int before = total(source, first, second);
        int moved = FluidPipeTransferController.distribute(
            source,
            900,
            450,
            List.of(
                new FluidPipeTransferEndpoint(true, first),
                new FluidPipeTransferEndpoint(true, second)
            )
        );

        assertEquals(600, moved);
        assertEquals(300, source.getFluidInTank(0).getAmount());
        assertEquals(300, first.getFluidInTank(0).getAmount());
        assertEquals(300, second.getFluidInTank(0).getAmount());
        assertEquals(before, total(source, first, second));
    }

    @Test
    void oneConnectionCannotMoveMoreThanLegacyMediumPipeBandwidth() {
        VersionedFluidTank source = tank(900);
        VersionedFluidTank destination = tank(0);

        assertEquals(
            450,
            FluidPipeTransferController.distribute(
                source,
                900,
                450,
                List.of(new FluidPipeTransferEndpoint(false, destination))
            )
        );
        assertEquals(450, source.getFluidInTank(0).getAmount());
        assertEquals(450, destination.getFluidInTank(0).getAmount());
    }

    @Test
    void incompatibleDestinationCannotDestroyOrDuplicateSource() {
        VersionedFluidTank source = tank(900);
        VersionedFluidTank water = new VersionedFluidTank(900, () -> { });
        water.fill(
            new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1),
            IFluidHandler.FluidAction.EXECUTE
        );

        assertEquals(
            0,
            FluidPipeTransferController.distribute(
                source,
                900,
                450,
                List.of(new FluidPipeTransferEndpoint(true, water))
            )
        );
        assertEquals(900, source.getFluidInTank(0).getAmount());
        assertEquals(1, water.getFluidInTank(0).getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(
            new FluidStack(Gt6Fluids.STEAM.get(), 1),
            source.getFluidInTank(0)
        ));
    }

    private static VersionedFluidTank tank(int amount) {
        VersionedFluidTank tank = new VersionedFluidTank(900, () -> { });
        if (amount > 0) {
            tank.fill(
                new FluidStack(Gt6Fluids.STEAM.get(), amount),
                IFluidHandler.FluidAction.EXECUTE
            );
        }
        return tank;
    }

    private static int total(VersionedFluidTank... tanks) {
        int total = 0;
        for (VersionedFluidTank tank : tanks) {
            total += tank.getFluidInTank(0).getAmount();
        }
        return total;
    }
}
