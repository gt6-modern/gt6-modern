// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.food;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.bee.BumbleComb;
import org.gt6modern.core.machine.FoodTrackerState;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Edible comb items. Pinned legacy {@code 3703e403} {@code MultiItemFood.java:226-239}:
 * the Honey, Water, Jungle, Shroomy and Royal combs carry the identical
 * {@code FoodStat(1, 0.1F, 20, C+37, 0.50F, 0, 0, 0, 20, 0, eat, null, F, T, F, T)} row; the
 * other combs are not food. Kept outside the audited 134-row multi-item FoodStat domain
 * because combs are registered by their own combination registry rather than
 * {@code standalone_multi_item_food_*} ids.
 */
public final class CombFoodDefinitions {
    private static final List<FoodItemDefinition> ENTRIES = List.of(
        comb(BumbleComb.HONEY, 226),
        comb(BumbleComb.WATER, 227),
        comb(BumbleComb.JUNGLE, 232),
        comb(BumbleComb.SHROOM, 234),
        comb(BumbleComb.ROYAL, 239));

    private CombFoodDefinitions() {
    }

    public static List<FoodItemDefinition> all() {
        return ENTRIES;
    }

    public static Optional<FoodItemDefinition> find(NamespacedId itemId) {
        for (FoodItemDefinition definition : ENTRIES) {
            if (definition.itemId().equals(itemId)) return Optional.of(definition);
        }
        return Optional.empty();
    }

    private static FoodItemDefinition comb(BumbleComb comb, int legacyLine) {
        return new FoodItemDefinition(
            NamespacedId.parse("gt6modern:comb_" + comb.id()),
            1, 0.1F,
            new FoodTrackerState.Values(0, 0, 0, 20, 0, 0),
            false, true, false, true,
            Optional.empty(), false, List.of(),
            "legacy-reference/src/main/java/gregtech/items/MultiItemFood.java", legacyLine);
    }
}
