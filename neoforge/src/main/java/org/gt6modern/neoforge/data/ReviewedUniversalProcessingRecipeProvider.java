// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.generated.GeneratedReviewedUniversalRecipes;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeJson;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeReloadListener;

/** Claims and writes every provenance-reviewed universal recipe during runData. */
public final class ReviewedUniversalProcessingRecipeProvider implements DataProvider {
    private final PackOutput output;
    private final CompletableFuture<HolderLookup.Provider> registries;

    public ReviewedUniversalProcessingRecipeProvider(
        PackOutput output,
        CompletableFuture<HolderLookup.Provider> registries
    ) {
        this.output = output;
        this.registries = registries;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return registries.thenCompose(provider -> {
            List<CompletableFuture<?>> writes = new ArrayList<>();
            for (UniversalProcessingRecipe recipe : GeneratedReviewedUniversalRecipes.all()) {
                Path target = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve(recipe.id().value().namespace())
                    .resolve(UniversalProcessingRecipeReloadListener.DIRECTORY)
                    .resolve(recipe.id().value().path() + ".json");
                writes.add(DataProvider.saveStable(
                    cache,
                    UniversalProcessingRecipeJson.encode(recipe, provider),
                    target
                ));
            }
            return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
        });
    }

    @Override
    public String getName() {
        return "Reviewed GT6 Modern universal processing recipes";
    }
}
