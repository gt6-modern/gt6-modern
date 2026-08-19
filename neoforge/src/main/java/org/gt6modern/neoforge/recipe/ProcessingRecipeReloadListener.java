// SPDX-License-Identifier: AGPL-3.0-or-later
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
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.slf4j.Logger;

/** Loads data/&lt;namespace&gt;/gt6modern/processing_recipes/*.json transactionally. */
public final class ProcessingRecipeReloadListener extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "gt6modern/processing_recipes";

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Logger LOGGER = LogUtils.getLogger();

    private final ProcessingRecipeManager manager;

    public ProcessingRecipeReloadListener() {
        this(ProcessingRecipeManager.instance());
    }

    ProcessingRecipeReloadListener(ProcessingRecipeManager manager) {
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
        List<ProcessingRecipe> decoded = new ArrayList<>();
        resources.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> decoded.add(
                ProcessingRecipeJson.decode(entry.getKey(), entry.getValue())
            ));
        manager.replace(decoded);
        LOGGER.info("Loaded {} GT6 Modern processing recipes", decoded.size());
    }
}
