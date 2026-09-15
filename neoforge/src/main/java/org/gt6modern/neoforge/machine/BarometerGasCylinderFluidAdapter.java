// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;

/** Registry identity bridge for a barometer gas cylinder's one tank. */
final class BarometerGasCylinderFluidAdapter {
    Optional<FluidVolume> toCore(FluidStack stack) {
        if (stack.isEmpty() || stack.getFluid() == Fluids.EMPTY) return Optional.empty();
        // The core snapshot deliberately has no component field. Accepting components here would
        // let a successful fill silently erase them when the stack is later read back.
        if (!FluidStack.isSameFluidSameComponents(stack, new FluidStack(stack.getFluid(), stack.getAmount()))) {
            return Optional.empty();
        }
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return id == null ? Optional.empty() : Optional.of(new FluidVolume(FluidId.parse(id.toString()), stack.getAmount()));
    }

    FluidStack toPlatform(FluidVolume volume) {
        Fluid fluid = BuiltInRegistries.FLUID.getOptional(ResourceLocation.parse(volume.fluidId().toString()))
            .orElseThrow(() -> new IllegalArgumentException("Unknown barometer gas cylinder fluid: " + volume.fluidId()));
        if (fluid == Fluids.EMPTY) throw new IllegalArgumentException("Empty fluid cannot represent gas cylinder contents");
        return new FluidStack(fluid, Math.toIntExact(volume.amountMb()));
    }

    boolean isResolvable(FluidId id) {
        try {
            return BuiltInRegistries.FLUID.getOptional(ResourceLocation.parse(id.toString()))
                .filter(fluid -> fluid != Fluids.EMPTY).isPresent();
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
