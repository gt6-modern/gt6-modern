// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

/**
 * Behavioral flags of a processing recipe, aligned with the legacy defaults in
 * {@code gregapi/recipes/Recipe.java} L679–683: {@code mCanBeBuffered = T},
 * {@code mNeedsEmptyOutput = F}, {@code mNoNBTChecks = F}.
 */
public record RecipeFlags(
    boolean needsEmptyOutput,
    boolean noNBTChecks,
    boolean canBeBuffered
) {
    /** Legacy default: outputs may merge into non-empty slots, NBT is checked, buffering works. */
    public static final RecipeFlags LEGACY_DEFAULTS = new RecipeFlags(false, false, true);

    /** The legacy {@code setNeedEmptyOut()} chain setter. */
    public RecipeFlags withNeedsEmptyOutput() {
        return new RecipeFlags(true, noNBTChecks, canBeBuffered);
    }

    /** The legacy {@code setNoNBTChecks()} chain setter. */
    public RecipeFlags withNoNBTChecks() {
        return new RecipeFlags(needsEmptyOutput, true, canBeBuffered);
    }

    /** The legacy {@code setNoBuffering()} chain setter. */
    public RecipeFlags withNoBuffering() {
        return new RecipeFlags(needsEmptyOutput, noNBTChecks, false);
    }
}
