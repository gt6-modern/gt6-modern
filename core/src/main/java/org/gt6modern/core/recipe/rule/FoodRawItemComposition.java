// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/** Unprefixed vanilla raw-meat item data from LoaderItemData. */
public final class FoodRawItemComposition {
    public record Meat(MaterialId material, MaterialAmount amount) {}
    private static final Meat RAW = new Meat(MaterialId.gt6Modern("meat_raw"),
        new MaterialAmount(MaterialAmount.UNITS_PER_WHOLE * 2));
    private static final Map<NamespacedId, Meat> VANILLA_MEAT = Map.of(
        NamespacedId.parse("minecraft:beef"), RAW,
        NamespacedId.parse("minecraft:porkchop"), RAW,
        NamespacedId.parse("minecraft:chicken"), RAW);

    private FoodRawItemComposition() {}

    public static Optional<Meat> vanillaMeat(NamespacedId item) {
        return Optional.ofNullable(VANILLA_MEAT.get(item));
    }

    private static final MaterialId FISH_RAW = MaterialId.gt6Modern("fish_raw");
    private static final MaterialId BONE = MaterialId.gt6Modern("bone");
    private static final MaterialId FISH_OIL = MaterialId.gt6Modern("fish_oil");

    /** Narrowed L384 projection for the item-data components this model actually knows.
     * <p>Legacy Food L381-384 sums every component whose material carries
     * {@code TD.Properties.MEAT} and switches the dust to {@code MT.FishRotten} when any component
     * carries {@code TD.Properties.ROTTEN}. Neither property is modelled in the modern material
     * catalogue, and {@link FoodFishComposition#vanilla()} only ever yields fish_raw / bone /
     * fish_oil, so the reachable behaviour is the fish_raw sum. Unknown components are rejected
     * instead of being silently dropped, so a future rotten- or meat-bearing component cannot be
     * mis-summed without a test failure. */
    public static Meat fishMeat(java.util.List<FoodFishComposition.Component> composition) {
        long units = 0;
        for (FoodFishComposition.Component component : composition) {
            if (component.material().equals(FISH_RAW)) {
                units += component.amount().units();
            } else if (!component.material().equals(BONE) && !component.material().equals(FISH_OIL)) {
                throw new IllegalArgumentException("Unmodelled fish component " + component.material()
                    + ": Food L384 sums every MEAT component and selects FishRotten on ROTTEN");
            }
        }
        return new Meat(FISH_RAW, new MaterialAmount(units));
    }
}
