// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Registry-aware universal resources are decoded before atomically publishing a replacement. */
public final class UniversalProcessingRecipeReloadListener extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "gt6modern/universal_recipes";
    private final UniversalProcessingRecipeManager manager;
    private final HolderLookup.Provider registries;

    public UniversalProcessingRecipeReloadListener(HolderLookup.Provider registries) {
        this(UniversalProcessingRecipeManager.instance(), registries);
    }
    UniversalProcessingRecipeReloadListener(UniversalProcessingRecipeManager manager, HolderLookup.Provider registries) {
        super(new GsonBuilder().disableHtmlEscaping().create(), DIRECTORY);
        this.manager = java.util.Objects.requireNonNull(manager);
        this.registries = java.util.Objects.requireNonNull(registries);
    }
    @Override
    protected void apply(Map<ResourceLocation, JsonElement> resources, ResourceManager resourceManager, ProfilerFiller profiler) {
        reload(resources);
    }
    void reload(Map<ResourceLocation, JsonElement> resources) {
        var context = UniversalProcessingRecipeJson.context(registries);
        var decoded = resources.entrySet().stream().sorted(Map.Entry.comparingByKey())
            .map(entry -> UniversalProcessingRecipeJson.decode(
                entry.getKey(), entry.getValue(), context)).toList();
        manager.replace(decoded, registries);
    }
}
