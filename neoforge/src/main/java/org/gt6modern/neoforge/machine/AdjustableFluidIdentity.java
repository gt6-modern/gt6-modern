// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidVolume;

/** Versioned full-identity extension; old id/amount-only snapshots remain readable. */
final class AdjustableFluidIdentity {
    private static final String VERSION = "fluid_identity_version";
    private static final String IDENTITY = "fluid_identity";
    private AdjustableFluidIdentity() { }
    static RegistryAccess registries() { return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY); }
    static void save(CompoundTag tag, FluidStack identity, HolderLookup.Provider registries) {
        if (identity.isEmpty()) return;
        tag.putInt(VERSION, 1);
        tag.put(IDENTITY, identity.copyWithAmount(1).save(registries));
    }
    static FluidStack read(CompoundTag tag, FluidVolume volume, FluidStack legacyIdentity, HolderLookup.Provider registries) {
        if (!tag.contains(VERSION) && !tag.contains(IDENTITY)) return legacyIdentity;
        if (volume == null || !tag.contains(VERSION, Tag.TAG_INT) || tag.getInt(VERSION) != 1
            || !tag.contains(IDENTITY, Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Invalid adjustable fluid identity schema");
        var identity = FluidStack.parse(registries, tag.getCompound(IDENTITY))
            .orElseThrow(() -> new IllegalArgumentException("Invalid adjustable fluid components"));
        if (identity.isEmpty() || identity.getAmount() != 1
            || !BuiltInRegistries.FLUID.getKey(identity.getFluid()).toString().equals(volume.fluidId().toString())) {
            throw new IllegalArgumentException("Inconsistent adjustable fluid identity");
        }
        return identity;
    }
}
