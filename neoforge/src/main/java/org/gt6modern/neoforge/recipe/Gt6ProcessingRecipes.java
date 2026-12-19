// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/** Attaches the custom processing-recipe loader to every server data reload. */
public final class Gt6ProcessingRecipes {
    private Gt6ProcessingRecipes() {
    }

    public static void bootstrap() {
        OreDictionaryProcessingDomain.register();
        OreDictionaryFurnaceNativeDomain.register();
        OreDictionaryWoodNativeDomain.register();
        B02OvenSmeltingNativeDomain.register();
        NeoForge.EVENT_BUS.addListener(Gt6ProcessingRecipes::onAddReloadListener);
    }

    static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new CombinedProcessingRecipeReloadListener(event.getRegistryAccess()));
    }

    static void reload(ProcessingRecipeManager materials, FluidProcessingRecipeManager fluids,
            UniversalProcessingRecipeManager universal, net.minecraft.core.HolderLookup.Provider registries,
            java.util.Map<net.minecraft.resources.ResourceLocation, com.google.gson.JsonElement> materialResources,
            java.util.Map<net.minecraft.resources.ResourceLocation, com.google.gson.JsonElement> fluidResources,
            java.util.Map<net.minecraft.resources.ResourceLocation, com.google.gson.JsonElement> universalResources) {
        var decodedMaterials=materialResources.entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
            .map(entry->ProcessingRecipeJson.decode(entry.getKey(),entry.getValue())).toList();
        var decodedFluids=fluidResources.entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
            .map(entry->FluidProcessingRecipeJson.decode(entry.getKey(),entry.getValue())).toList();
        var universalContext=UniversalProcessingRecipeJson.context(registries);
        var decodedUniversal=universalResources.entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
            .map(entry->UniversalProcessingRecipeJson.decode(
                entry.getKey(),entry.getValue(),universalContext)).toList();
        universal.replaceAll(ProcessingRecipeManager.prepare(decodedMaterials),
            FluidProcessingRecipeManager.prepare(decodedFluids),decodedUniversal,registries);
    }
}
