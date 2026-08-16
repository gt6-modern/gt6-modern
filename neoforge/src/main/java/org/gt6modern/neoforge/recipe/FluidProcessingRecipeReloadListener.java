// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.slf4j.Logger;

/** Loads data/&lt;namespace&gt;/gt6modern/fluid_processing_recipes/*.json atomically. */
public final class FluidProcessingRecipeReloadListener
    extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "gt6modern/fluid_processing_recipes";

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Logger LOGGER = LogUtils.getLogger();
    private final FluidProcessingRecipeManager manager;

    public FluidProcessingRecipeReloadListener() {
        this(FluidProcessingRecipeManager.instance());
    }

    FluidProcessingRecipeReloadListener(FluidProcessingRecipeManager manager) {
        super(GSON, DIRECTORY);
        this.manager = manager;
    }

    @Override
    protected void apply(
        Map<ResourceLocation, JsonElement> resources,
        ResourceManager resourceManager,
        ProfilerFiller profiler
    ) {
        reload(resources);
    }

    void reload(Map<ResourceLocation, JsonElement> resources) {
        List<FluidProcessingRecipe> decoded = new ArrayList<>();
        resources.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> decoded.add(
                FluidProcessingRecipeJson.decode(entry.getKey(), entry.getValue())
            ));
        manager.replace(decoded);
        LOGGER.info("Loaded {} GT6 Modern fluid processing recipes", decoded.size());
    }
}
