// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Optional;

/** Nutrition-dependent can selection from pinned RM.food_can L740-753. */
public final class FoodCanningRule {
    private FoodCanningRule() {}

    /** Zero-based entry in the source six-can family, and matching empty-can count. */
    public record Portion(int canCount, int familyIndex) {}

    public static Optional<Portion> evaluate(int foodValue) {
        if (foodValue <= 0) return Optional.empty();
        var portion = switch (foodValue / 2) {
            case 0, 1 -> new Portion(1, 0);
            case 2 -> new Portion(1, 1);
            case 3 -> new Portion(1, 2);
            case 4 -> new Portion(1, 3);
            case 5 -> new Portion(1, 4);
            case 8, 9 -> new Portion(2, 3);
            case 10, 11 -> new Portion(2, 4);
            case 15, 16, 17 -> new Portion(3, 4);
            case 20, 21, 22, 23 -> new Portion(4, 4);
            case 25, 26, 27, 28, 29 -> new Portion(5, 4);
            default -> new Portion(foodValue / 12, 5);
        };
        return Optional.of(portion);
    }
}
