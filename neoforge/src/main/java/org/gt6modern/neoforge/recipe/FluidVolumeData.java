// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.fluid.FluidDefinition;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.registry.DomainRegistry;

/** Codec DTO for one positive fluid quantity. */
public record FluidVolumeData(ResourceLocation fluid, long amountMb) {
    private static final Codec<Long> POSITIVE_LONG = Codec.LONG.validate(value ->
        value > 0
            ? DataResult.success(value)
            : DataResult.error(() -> "Fluid amount must be positive: " + value)
    );

    public static final Codec<FluidVolumeData> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            ResourceLocation.CODEC.fieldOf("fluid").forGetter(FluidVolumeData::fluid),
            POSITIVE_LONG.fieldOf("amount_mb").forGetter(FluidVolumeData::amountMb)
        ).apply(instance, FluidVolumeData::new)
    );

    public FluidVolume toCore(DomainRegistry<FluidId, FluidDefinition> fluids) {
        FluidId id = new FluidId(fluid.getNamespace(), fluid.getPath());
        // D143: vanilla water is a real runtime fluid outside the GT6 catalog;
        // it is resolved by the platform at consumption time, not by the catalog.
        if (!"minecraft:water".equals(fluid.toString())) {
            fluids.require(id);
        }
        return new FluidVolume(id, amountMb);
    }

    public static FluidVolumeData fromCore(FluidVolume volume) {
        return new FluidVolumeData(
            ResourceLocation.parse(volume.fluidId().toString()),
            volume.amountMb()
        );
    }
}
