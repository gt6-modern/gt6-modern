// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodRawItemComposition} (zero test references): the unprefixed
 * vanilla raw-meat data from LoaderItemData and the Food L384 fish-meat summation. */
class FoodRawItemCompositionTest {
    @Test
    void aRottenComponentSelectsFishRottenAndIsSummedAsMeat() {
        List<FoodFishComposition.Component> composition = List.of(
            new FoodFishComposition.Component(FISH_RAW, MaterialAmount.ofWholeFraction(2, 1)),
            new FoodFishComposition.Component(BONE, MaterialAmount.ONE_WHOLE),
            new FoodFishComposition.Component(MaterialId.gt6Modern("fish_rotten"),
                MaterialAmount.ofWholeFraction(1, 1)));
        FoodRawItemComposition.Meat meat = FoodRawItemComposition.fishMeat(composition);
        assertEquals(MaterialId.gt6Modern("fish_rotten"), meat.material(),
            "legacy selects FishRotten when any component carries ROTTEN");
        assertEquals(MaterialAmount.UNITS_PER_WHOLE * 3, meat.amount().units(),
            "rotten flesh is MEAT too, so it is summed with the raw flesh; bone is not");
    }

    @Test
    void unmodelledFishComponentsFailInsteadOfBeingSilentlyDropped() {
        List<FoodFishComposition.Component> composition = List.of(
            new FoodFishComposition.Component(FISH_RAW, MaterialAmount.ofWholeFraction(1, 1)),
            new FoodFishComposition.Component(MaterialId.gt6Modern("mystery_meat"),
                MaterialAmount.ONE_WHOLE));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> FoodRawItemComposition.fishMeat(composition));
        assertTrue(error.getMessage().contains("MEAT"), error.getMessage());
    }

    private static final MaterialId MEAT_RAW = MaterialId.gt6Modern("meat_raw");
    private static final MaterialId FISH_RAW = MaterialId.gt6Modern("fish_raw");
    private static final MaterialId BONE = MaterialId.gt6Modern("bone");
    private static final MaterialId FISH_OIL = MaterialId.gt6Modern("fish_oil");

    @Test
    void vanillaMeatsResolveToTwoWholeRawMeat() {
        for (String item : new String[] { "minecraft:beef", "minecraft:porkchop", "minecraft:chicken" }) {
            FoodRawItemComposition.Meat meat = FoodRawItemComposition.vanillaMeat(NamespacedId.parse(item)).orElseThrow();
            assertEquals(MEAT_RAW, meat.material(), item);
            assertEquals(MaterialAmount.UNITS_PER_WHOLE * 2, meat.amount().units(), item);
        }
    }

    @Test
    void nonMeatItemsDoNotResolve() {
        assertEquals(Optional.empty(), FoodRawItemComposition.vanillaMeat(NamespacedId.parse("minecraft:bread")));
        assertEquals(Optional.empty(), FoodRawItemComposition.vanillaMeat(NamespacedId.parse("gt6modern:food_0")));
    }

    @Test
    void fishMeatSumsFishRawAndIgnoresTheModelledNonMeatComponents() {
        List<FoodFishComposition.Component> composition = List.of(
            new FoodFishComposition.Component(FISH_RAW, MaterialAmount.ofWholeFraction(2, 1)),
            new FoodFishComposition.Component(BONE, MaterialAmount.ONE_WHOLE),
            new FoodFishComposition.Component(FISH_OIL, MaterialAmount.ofWholeFraction(3, 1)),
            new FoodFishComposition.Component(FISH_RAW, MaterialAmount.ofWholeFraction(1, 1)));
        FoodRawItemComposition.Meat meat = FoodRawItemComposition.fishMeat(composition);
        assertEquals(FISH_RAW, meat.material());
        assertEquals(MaterialAmount.UNITS_PER_WHOLE * 3, meat.amount().units(),
            "only the fish_raw flesh contributes; bone and fish_oil are not MEAT");
    }

}
