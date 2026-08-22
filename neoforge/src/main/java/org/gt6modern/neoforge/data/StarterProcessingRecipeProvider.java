// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.gt6modern.core.recipe.generated.GeneratedReviewedGeneralizedRecipes;
import org.gt6modern.neoforge.recipe.ProcessingRecipeJson;
import org.gt6modern.neoforge.recipe.ProcessingRecipeReloadListener;

/** Generates the provenance-audited starter Crusher recipe data files. */
public final class StarterProcessingRecipeProvider implements DataProvider {
    private final PackOutput output;

    public StarterProcessingRecipeProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (ProcessingRecipe recipe : all()) {
            Path target = output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve(recipe.id().value().namespace())
                .resolve(ProcessingRecipeReloadListener.DIRECTORY)
                .resolve(recipe.id().value().path() + ".json");
            writes.add(DataProvider.saveStable(
                cache,
                ProcessingRecipeJson.encode(recipe),
                target
            ));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Starter GT6 Modern processing recipes";
    }

    /** Starter Crusher slice plus the reviewed generalized (item+fluid, chance) recipes. */
    public static List<ProcessingRecipe> all() {
        return Stream.concat(
            StarterProcessingRecipes.all().stream(),
            GeneratedReviewedGeneralizedRecipes.all().stream()
        ).toList();
    }
}
