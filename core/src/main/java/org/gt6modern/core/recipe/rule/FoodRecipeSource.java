// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

/** F05 source evidence sidecar; not a field in the shared executable recipe shape. */
public record FoodRecipeSource(String sourceEntryKey, String legacyFile, String legacyLines,
                               String legacySymbol, String legacyCommit) {
    public static final String PINNED_COMMIT = "3703e40308c8c030763fd6297dea8b210d2a77b1";
}
