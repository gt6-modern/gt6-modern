// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.junit.jupiter.api.Test;

class FluidStackAdapterTest {
    private final FluidStackAdapter adapter = new FluidStackAdapter();

    @Test
    void everyApprovedFluidRoundTripsByStableIdentityAndAmount() {
        java.util.List<FluidId> ids = new java.util.ArrayList<>();
        ids.add(StarterFluids.WATER);
        ids.addAll(Gt6Fluids.catalog().entries().stream().map(entry -> entry.id()).toList());
        for (FluidId id : ids) {
            FluidVolume expected = new FluidVolume(id, 37);
            assertEquals(expected, adapter.toCore(adapter.toPlatform(expected)).orElseThrow());
        }
    }

    @Test
    void vanillaLavaRoundTripsWithoutChangingWaterOrCatalogRoutes() {
        var lava = new FluidVolume(FluidId.parse("minecraft:lava"), 1_000);
        assertEquals(lava, adapter.toCore(new FluidStack(Fluids.LAVA, 1_000)).orElseThrow());
        assertEquals(Fluids.LAVA, adapter.toPlatform(lava).getFluid());
        assertEquals(1_000, adapter.toPlatform(lava).getAmount());
        assertEquals(Fluids.WATER, adapter.toPlatform(new FluidVolume(StarterFluids.WATER, 37)).getFluid());
        assertEquals(new FluidVolume(StarterFluids.WATER, 37),
            adapter.toCore(new FluidStack(Fluids.WATER, 37)).orElseThrow());
        everyApprovedFluidRoundTripsByStableIdentityAndAmount();
    }

    @Test
    void everyOwnedFluidTypePreservesPhysicalCatalogProperties() {
        for (var entry : Gt6Fluids.catalog().entries()) {
            var type = Gt6Fluids.source(entry.id()).get().getFluidType();
            assertEquals(entry.temperatureKelvin(), type.getTemperature());
            assertEquals(entry.density(), type.getDensity());
            assertEquals(entry.viscosity(), type.getViscosity());
            assertEquals(entry.luminosity(), type.getLightLevel());
        }
    }

    @Test
    void unapprovedPlatformAndCoreFluidsFailClosed() {
        assertEquals(
            java.util.Optional.empty(),
            adapter.toCore(FluidStack.EMPTY)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> adapter.toPlatform(new FluidVolume(FluidId.gt6Modern("unknown"), 1))
        );
    }
}
