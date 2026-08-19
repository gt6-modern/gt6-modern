// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.junit.jupiter.api.Test;

class VersionedFluidTankTest {
    @Test
    void neoForgeTransferSimulationAndPersistenceDoNotDuplicateFluid() {
        AtomicInteger changes = new AtomicInteger();
        VersionedFluidTank original = new VersionedFluidTank(1_000, changes::incrementAndGet);
        FluidStack water = new FluidStack(Fluids.WATER, 1_200);

        assertEquals(1_000, original.fill(water, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(original.getFluidInTank(0).isEmpty());
        assertEquals(1_000, original.fill(water, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1, changes.get());
        assertEquals(
            400,
            original.drain(400, IFluidHandler.FluidAction.SIMULATE).getAmount()
        );
        assertEquals(1_000, original.getFluidInTank(0).getAmount());

        CompoundTag saved = original.save();
        VersionedFluidTank restored = new VersionedFluidTank(1_000, changes::incrementAndGet);
        restored.load(saved);
        assertEquals(1_000, restored.getFluidInTank(0).getAmount());
        assertEquals(1_000, restored.drain(2_000, IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertTrue(restored.getFluidInTank(0).isEmpty());
    }

    @Test
    void malformedOrUnknownStateFailsClosed() {
        VersionedFluidTank tank = new VersionedFluidTank(1_000, () -> { });
        CompoundTag unknown = tank.save();
        unknown.putInt("schema_version", 2);
        assertThrows(IllegalArgumentException.class, () -> tank.load(unknown));

        CompoundTag incomplete = tank.save();
        incomplete.putString("fluid_id", "minecraft:water");
        assertThrows(IllegalArgumentException.class, () -> tank.load(incomplete));
    }
}
