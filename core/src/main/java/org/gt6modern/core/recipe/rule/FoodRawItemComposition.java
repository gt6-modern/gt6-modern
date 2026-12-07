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

    private static final MaterialId FISH_RAW = MaterialId.gt6Modern("fish_raw");
    private static final MaterialId FISH_ROTTEN = MaterialId.gt6Modern("fish_rotten");
    private static final MaterialId BONE = MaterialId.gt6Modern("bone");
    private static final MaterialId FISH_OIL = MaterialId.gt6Modern("fish_oil");

    private FoodRawItemComposition() {}

    public static Optional<Meat> vanillaMeat(NamespacedId item) {
        return Optional.ofNullable(VANILLA_MEAT.get(item));
    }

    /** Legacy Food L381-384 for the fish item data this model carries.
     * <p>The legacy loop sums every component whose material carries
     * {@code TD.Properties.MEAT} and selects {@code MT.FishRotten} when any component carries
     * {@code TD.Properties.ROTTEN}. Within the modelled fish data the MEAT members are fish_raw and
     * fish_rotten, and fish_rotten is the only ROTTEN member, so both properties are honoured here.
     * Bone and fish_oil are neither MEAT nor ROTTEN and are skipped. Any other component is
     * rejected instead of silently summed, so a future MEAT or ROTTEN member cannot be mis-handled
     * without a failure. */
    public static Meat fishMeat(java.util.List<FoodFishComposition.Component> composition) {
        long meatUnits = 0;
        boolean rotten = false;
        for (FoodFishComposition.Component component : composition) {
            MaterialId material = component.material();
            if (material.equals(FISH_RAW)) {
                meatUnits += component.amount().units();
            } else if (material.equals(FISH_ROTTEN)) {
                rotten = true;
                meatUnits += component.amount().units();
            } else if (!material.equals(BONE) && !material.equals(FISH_OIL)) {
                throw new IllegalArgumentException("Unmodelled fish component " + material
                    + ": Food L384 sums every MEAT component and selects FishRotten on ROTTEN");
            }
        }
        return new Meat(rotten ? FISH_ROTTEN : FISH_RAW, new MaterialAmount(meatUnits));
    }
}
