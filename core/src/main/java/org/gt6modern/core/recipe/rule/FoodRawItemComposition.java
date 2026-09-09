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

    /** Food L384 sums the MEAT component without the fish-oil recipe's half-yield transform. */
    public static Meat fishMeat(java.util.List<FoodFishComposition.Component> composition) {
        long units = composition.stream()
            .filter(component -> component.material().equals(MaterialId.gt6Modern("fish_raw")))
            .mapToLong(component -> component.amount().units()).sum();
        return new Meat(MaterialId.gt6Modern("fish_raw"), new MaterialAmount(units));
    }
}
