// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;

/** Pure-core projection for the finite legacy colored carriers that have real block-state registration. */
public final class LegacyColoredRecipeStacks {
    private static final NamespacedId BLOCK_STATE = NamespacedId.parse("minecraft:block_state");
    private static final Set<String> FULL = Set.of("asphalt", "glass", "glass_glow", "cfoam", "cfoam_fresh",
        "concrete", "concrete_reinforced");
    private static final Set<String> SLAB = Set.of(
        "asphalt", "glass", "glass_glow", "cfoam", "concrete", "concrete_reinforced"
    );

    private LegacyColoredRecipeStacks() {
    }

    /** Registry path without namespace; unknown or non-stateful paths fail closed. */
    public static Optional<RecipeItemStack> resolveBlock(String registryPath, int color) {
        return FULL.contains(registryPath) ? stack(registryPath, color) : Optional.empty();
    }

    /** Full-block registry path without namespace; only actually registered primary slabs are accepted. */
    public static Optional<RecipeItemStack> resolveSlab(String fullBlockRegistryPath, int color) {
        return SLAB.contains(fullBlockRegistryPath) ? stack(fullBlockRegistryPath + "_slab", color) : Optional.empty();
    }

    private static Optional<RecipeItemStack> stack(String registryPath, int color) {
        if (color < 0 || color > 15) return Optional.empty();
        Map<NamespacedId, String> components = Map.of(BLOCK_STATE, "{\"color\":\"" + color + "\"}");
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:" + registryPath), 1, Set.of(),
            components, new RecipeComponentPatch(components, Set.of()), Optional.empty()));
    }
}
