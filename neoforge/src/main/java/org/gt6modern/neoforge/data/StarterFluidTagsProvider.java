// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.neoforge.tag.Gt6FluidTags;

/** Generates the local semantic and conventional common tags for Phase 6 fluids. */
public final class StarterFluidTagsProvider extends TagsProvider<Fluid> {
    public StarterFluidTagsProvider(
        PackOutput output,
        CompletableFuture<HolderLookup.Provider> lookupProvider,
        ExistingFileHelper existingFileHelper
    ) {
        super(output, Registries.FLUID, lookupProvider, Gt6ModernCore.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider lookupProvider) {
        CompleteFluidCatalog.loadDefault().entries().forEach(entry -> {
            ResourceKey<Fluid> key = key(entry.id().value().path());
            tag(Gt6FluidTags.ALL).add(key);
            if (entry.phase() == FluidPhase.LIQUID) tag(Gt6FluidTags.LIQUID).add(key);
            if (entry.phase() == FluidPhase.GAS) tag(Gt6FluidTags.GAS).add(key);
            if (entry.phase() == FluidPhase.PLASMA) tag(Gt6FluidTags.PLASMA).add(key);
        });
        tag(Gt6FluidTags.STEAM).add(key("steam"));
        tag(Gt6FluidTags.DISTILLED_WATER).add(key("distilled_water"));
        tag(Gt6FluidTags.MOLTEN_METAL).add(
            key("molten_copper"),
            key("molten_tin"),
            key("molten_bronze")
        );
        tag(Gt6FluidTags.COMMON_MOLTEN_COPPER).add(key("molten_copper"));
        tag(Gt6FluidTags.COMMON_MOLTEN_TIN).add(key("molten_tin"));
        tag(Gt6FluidTags.COMMON_MOLTEN_BRONZE).add(key("molten_bronze"));
    }

    private static ResourceKey<Fluid> key(String path) {
        return ResourceKey.create(
            Registries.FLUID,
            ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, path)
        );
    }
}
