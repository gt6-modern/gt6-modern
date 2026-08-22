// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.Objects;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;

/**
 * One item input of a generalized processing recipe.
 *
 * <p>A count of {@code 0} keeps the legacy {@code IL.X.get(0)} template semantics: the variant
 * must be present in the machine for the recipe to match, but it is not consumed. Legacy source:
 * {@code gregapi/recipes/Recipe.java} treats zero-size inputs as match-only containers.</p>
 */
public record RecipeItemInput(MaterialFormVariant variant, long itemCount) {
    /** Chance basis point for a 0-count template input (never consumed). */
    public static final long TEMPLATE_COUNT = 0;

    public RecipeItemInput {
        Objects.requireNonNull(variant, "variant");
        if (itemCount < 0) {
            throw new IllegalArgumentException("Recipe item input count must not be negative");
        }
    }

    public static RecipeItemInput of(MaterialFormStack stack) {
        Objects.requireNonNull(stack, "stack");
        return new RecipeItemInput(stack.variant(), stack.itemCount());
    }

    /** True when this input only has to be present and is never consumed. */
    public boolean isTemplate() {
        return itemCount == TEMPLATE_COUNT;
    }

    /** True when this input is consumed by the process. */
    public boolean isConsumed() {
        return itemCount > TEMPLATE_COUNT;
    }
}
