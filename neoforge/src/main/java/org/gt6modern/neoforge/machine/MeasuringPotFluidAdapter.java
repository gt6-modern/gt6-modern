// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;

/** Registry-general platform identity bridge used only by the measuring pot. */
final class MeasuringPotFluidAdapter {
    Optional<FluidVolume> toCore(FluidStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return id == null ? Optional.empty() : Optional.of(
            new FluidVolume(FluidId.parse(id.toString()), stack.getAmount())
        );
    }

    FluidStack toPlatform(FluidVolume volume) {
        return new FluidStack(resolve(volume.fluidId()), Math.toIntExact(volume.amountMb()));
    }

    boolean isResolvable(FluidId id) {
        try {
            return BuiltInRegistries.FLUID.getOptional(ResourceLocation.parse(id.toString())).isPresent();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private Fluid resolve(FluidId id) {
        return BuiltInRegistries.FLUID.getOptional(ResourceLocation.parse(id.toString()))
            .orElseThrow(() -> new IllegalArgumentException("Unknown measuring pot fluid: " + id));
    }
}
