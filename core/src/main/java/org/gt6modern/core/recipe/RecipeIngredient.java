// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

/** A zero count reserves a distinct catalyst slot without consuming it. */
public record RecipeIngredient(RecipeItemSelector selector, long itemCount, boolean returnContainer) {
    public RecipeIngredient {
        java.util.Objects.requireNonNull(selector, "selector");
        if (itemCount < 0 || itemCount == 0 && returnContainer
                || selector instanceof RecipeItemSelector.EmptySlot && itemCount != 0) {
            throw new IllegalArgumentException("Invalid ingredient count/container return");
        }
    }
    public RecipeIngredient(RecipeItemSelector selector, long itemCount) {
        this(selector, itemCount, false);
    }
}
