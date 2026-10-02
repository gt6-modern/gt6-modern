// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;

/** Actual source form bindings needed by the food/potion domain, not a new form registry. */
public final class FoodMaterialItems {
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    // LoaderUnificationTargets L1305-1310. In particular Blaze overrides dustTiny, not dust.
    private static final Map<String, String> OVERRIDES = Map.of(
        "sugar/dust", "sugar", "redstone/dust", "redstone",
        "gunpowder/dust", "gunpowder", "glowstone/dust", "glowstone_dust",
        "blaze/dust_tiny", "blaze_powder");

    private FoodMaterialItems() {}

    public static Optional<RecipeItemStack> resolve(MaterialId material, String form, long count) {
        // Overrides are keyed by the caller's dialect; check before translating (#312).
        String vanilla = OVERRIDES.get(material.toString().replace("gt6modern:", "") + "/" + form);
        if (vanilla != null) return Optional.of(new RecipeItemStack(NamespacedId.parse("minecraft:" + vanilla),
            count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty()));
        String contentForm = org.gt6modern.core.content.CatalogFormVocabulary.catalogPath(form);
        if (!CONTENT.supports(material, contentForm)) return Optional.empty();
        var identity = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\"");
        return Optional.of(new RecipeItemStack(MaterialFormKeys.formItemId(contentForm), count,
            Set.of(), identity, new RecipeComponentPatch(identity, Set.of()), Optional.empty()));
    }

    public static RecipeItemSelector selector(RecipeItemStack resolved) {
        return new RecipeItemSelector.Item(resolved.itemId(), resolved.components());
    }
}
