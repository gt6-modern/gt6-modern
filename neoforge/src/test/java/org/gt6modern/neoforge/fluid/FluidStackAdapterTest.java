// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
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
        List<FluidId> ids = List.of(
            StarterFluids.WATER,
            StarterFluids.STEAM,
            StarterFluids.DISTILLED_WATER,
            StarterFluids.MOLTEN_COPPER,
            StarterFluids.MOLTEN_TIN,
            StarterFluids.MOLTEN_BRONZE
        );
        for (FluidId id : ids) {
            FluidVolume expected = new FluidVolume(id, 37);
            assertEquals(expected, adapter.toCore(adapter.toPlatform(expected)).orElseThrow());
        }
    }

    @Test
    void unapprovedPlatformAndCoreFluidsFailClosed() {
        assertEquals(
            java.util.Optional.empty(),
            adapter.toCore(new FluidStack(Fluids.LAVA, 1_000))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> adapter.toPlatform(new FluidVolume(FluidId.gt6Modern("unknown"), 1))
        );
    }
}
