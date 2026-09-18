// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/** Ordered item data used by Food L408-413, not a fictitious material-form identity. */
public final class FoodFishComposition {
    private static final MaterialId FISH_RAW = MaterialId.gt6Modern("fish_raw");
    private static final MaterialId BONE = MaterialId.gt6Modern("bone");
    private static final MaterialId FISH_OIL = MaterialId.gt6Modern("fish_oil");

    public record Component(MaterialId material, MaterialAmount amount) {}
    public record Yield(Component solid, MaterialAmount oil) {}

    // LoaderItemData L2597-2600; only metadata 0-3 exists without Mariculture.
    private static final Map<NamespacedId, List<Component>> VANILLA = vanillaBindings();

    private FoodFishComposition() {}

    public static Map<NamespacedId, List<Component>> vanilla() {
        return VANILLA;
    }

    private static Map<NamespacedId, List<Component>> vanillaBindings() {
        var bindings = new java.util.LinkedHashMap<NamespacedId, List<Component>>();
        bindings.put(NamespacedId.parse("minecraft:cod"), fish(2, 9, 2));
        bindings.put(NamespacedId.parse("minecraft:salmon"), fish(2, 9, 4));
        bindings.put(NamespacedId.parse("minecraft:tropical_fish"), fish(2, 9, 1));
        bindings.put(NamespacedId.parse("minecraft:pufferfish"), fish(1, 3, 1));
        return java.util.Collections.unmodifiableMap(bindings);
    }

    private static List<Component> fish(long flesh, long boneDenominator, long oil) {
        return List.of(new Component(FISH_RAW, MaterialAmount.ofWholeFraction(flesh, 1)),
            new Component(BONE, MaterialAmount.ofWholeFraction(1, boneDenominator)),
            new Component(FISH_OIL, MaterialAmount.ofWholeFraction(oil, 1)));
    }

    /** A missing item-data record takes the source fallback; an ordered record is not reordered. */
    public static Yield evaluate(List<Component> orderedItemData) {
        MaterialAmount oil = MaterialAmount.ONE_WHOLE;
        Component solid = null;
        if (orderedItemData == null) {
            solid = new Component(FISH_RAW, MaterialAmount.ONE_WHOLE);
        } else {
            for (Component component : orderedItemData) {
                if (component.material().equals(FISH_OIL)) {
                    oil = component.amount();
                } else if (!component.material().equals(BONE) || solid == null) {
                    solid = component.material().equals(FISH_RAW)
                        ? new Component(FISH_RAW, new MaterialAmount(component.amount().units() / 2))
                        : component;
                }
            }
        }
        return new Yield(solid, oil);
    }
}
