// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.Optional;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;

/** Converts the approved semantic fluid subset to and from live NeoForge stacks. */
public final class FluidStackAdapter {
    public Optional<FluidVolume> toCore(FluidStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        FluidId fluidId;
        if (Fluids.WATER.isSame(stack.getFluid())) {
            fluidId = StarterFluids.WATER;
        } else if (Gt6Fluids.STEAM.get().isSame(stack.getFluid())) {
            fluidId = StarterFluids.STEAM;
        } else {
            return Optional.empty();
        }
        return Optional.of(new FluidVolume(fluidId, stack.getAmount()));
    }

    public FluidStack toPlatform(FluidVolume volume) {
        int amount = Math.toIntExact(volume.amountMb());
        if (volume.fluidId().equals(StarterFluids.WATER)) {
            return new FluidStack(Fluids.WATER, amount);
        }
        if (volume.fluidId().equals(StarterFluids.STEAM)) {
            return new FluidStack(Gt6Fluids.STEAM.get(), amount);
        }
        throw new IllegalArgumentException("Unsupported platform fluid: " + volume.fluidId());
    }
}
