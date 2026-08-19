// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.StarterFluidProcessingRecipes;
import org.gt6modern.neoforge.recipe.FluidProcessingRecipeJson;
import org.gt6modern.neoforge.recipe.FluidProcessingRecipeReloadListener;

/** Generates the exact provenance-audited molten Bronze Mixer recipe. */
public final class StarterFluidProcessingRecipeProvider implements DataProvider {
    private final PackOutput output;

    public StarterFluidProcessingRecipeProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (FluidProcessingRecipe recipe : StarterFluidProcessingRecipes.all()) {
            Path target = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve(recipe.id().value().namespace())
                .resolve(FluidProcessingRecipeReloadListener.DIRECTORY)
                .resolve(recipe.id().value().path() + ".json");
            writes.add(DataProvider.saveStable(
                cache,
                FluidProcessingRecipeJson.encode(recipe),
                target
            ));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Starter GT6 Modern fluid processing recipes";
    }
}
