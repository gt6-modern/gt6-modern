// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.Optional;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;

/** Converts the complete semantic T127C fluid catalog to and from NeoForge stacks. */
public final class FluidStackAdapter {
    public Optional<FluidVolume> toCore(FluidStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        FluidId fluidId;
        if (Fluids.WATER.isSame(stack.getFluid())) {
            fluidId = StarterFluids.WATER;
        } else if (Fluids.LAVA.isSame(stack.getFluid())) {
            fluidId = FluidId.parse("minecraft:lava");
        } else {
            fluidId = Gt6Fluids.idOf(stack.getFluid()).orElse(null);
            if (fluidId == null) return Optional.empty();
        }
        return Optional.of(new FluidVolume(fluidId, stack.getAmount()));
    }

    public FluidStack toPlatform(FluidVolume volume) {
        int amount = Math.toIntExact(volume.amountMb());
        if (volume.fluidId().equals(StarterFluids.WATER)) {
            return new FluidStack(Fluids.WATER, amount);
        }
        if (volume.fluidId().equals(FluidId.parse("minecraft:lava"))) {
            return new FluidStack(Fluids.LAVA, amount);
        }
        return new FluidStack(Gt6Fluids.source(volume.fluidId()).get(), amount);
    }
}
