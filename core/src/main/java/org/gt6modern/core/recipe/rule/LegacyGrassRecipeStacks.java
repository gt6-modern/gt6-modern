// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;

/** Finite recipe projection for the six source-visible GT6 grass metadata states. */
public final class LegacyGrassRecipeStacks {
    private static final NamespacedId BLOCK_STATE = NamespacedId.parse("minecraft:block_state");

    private LegacyGrassRecipeStacks() {
    }

    public static Optional<RecipeItemStack> resolve(int variant) {
        if (variant < 0 || variant > 5) return Optional.empty();
        Map<NamespacedId, String> components = Map.of(
            BLOCK_STATE, "{\"variant\":\"" + variant + "\"}"
        );
        return Optional.of(new RecipeItemStack(
            NamespacedId.parse("gt6modern:grass"), 1, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty()
        ));
    }
}
