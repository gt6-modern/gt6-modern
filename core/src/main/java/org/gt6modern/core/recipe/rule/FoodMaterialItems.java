// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Optional;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;

/** Actual source form bindings needed by the food/potion domain, not a new form registry. */
public final class FoodMaterialItems {
    private FoodMaterialItems() {}

    public static Optional<RecipeItemStack> resolve(MaterialId material, String form, long count) {
        return CatalogRecipeFormResolver.resolve(material, form, count);
    }

    public static RecipeItemSelector selector(RecipeItemStack resolved) {
        return new RecipeItemSelector.Item(resolved.itemId(), resolved.components());
    }
}
