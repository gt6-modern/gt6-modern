// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.generated.GeneratedReviewedUniversalRecipes;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeReloadListener;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReviewedUniversalProcessingRecipeProviderByteParityTest {
    @TempDir Path outputRoot;

    @Test
    void providerEmitsBytesIdenticalToReviewedGeneratedResources() throws Exception {
        Path repoRoot = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path dataRoot = outputRoot.resolve("data");
        CompletableFuture<HolderLookup.Provider> registries = CompletableFuture.completedFuture(
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        var provider = new ReviewedUniversalProcessingRecipeProvider(new PackOutput(outputRoot), registries);
        provider.run(CachedOutput.NO_CACHE).join();

        List<UniversalProcessingRecipe> recipes = GeneratedReviewedUniversalRecipes.all();
        assertFalse(recipes.isEmpty(), "fixture list must be nonempty");
        for (UniversalProcessingRecipe recipe : recipes) {
            Path emitted = dataRoot.resolve(recipe.id().value().namespace())
                .resolve(UniversalProcessingRecipeReloadListener.DIRECTORY)
                .resolve(recipe.id().value().path() + ".json");
            Path expected = repoRoot.resolve("neoforge/src/generated/resources/data")
                .resolve(recipe.id().value().namespace())
                .resolve(UniversalProcessingRecipeReloadListener.DIRECTORY)
                .resolve(recipe.id().value().path() + ".json");
            assertArrayEquals(Files.readAllBytes(expected), Files.readAllBytes(emitted),
                "byte parity for " + recipe.id().value());
        }
    }
}
