// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodFishComposition} (zero test references): the fish food-yield
 * decision (Food L408-413), i.e. the missing-record fallback, oil extraction, ordered-data
 * preservation and the fish_raw halving. */
class FoodFishCompositionTest {
    private static final MaterialId FISH_RAW = MaterialId.gt6Modern("fish_raw");
    private static final MaterialId BONE = MaterialId.gt6Modern("bone");
    private static final MaterialId FISH_OIL = MaterialId.gt6Modern("fish_oil");

    private static FoodFishComposition.Component component(MaterialId material, long units) {
        return new FoodFishComposition.Component(material, new MaterialAmount(units));
    }

    @Test
    void nullRecordFallsBackToWholeRawFishAndOil() {
        FoodFishComposition.Yield yield = FoodFishComposition.evaluate(null);
        assertEquals(FISH_RAW, yield.solid().material());
        assertEquals(MaterialAmount.ONE_WHOLE, yield.solid().amount());
        assertEquals(MaterialAmount.ONE_WHOLE, yield.oil());
    }

    @Test
    void orderedDataHalvesFishRawAndTakesOil() {
        FoodFishComposition.Yield yield = FoodFishComposition.evaluate(List.of(
                component(FISH_RAW, 10L),
                component(FISH_OIL, 3L),
                component(BONE, 2L)));
        assertEquals(FISH_RAW, yield.solid().material());
        assertEquals(5L, yield.solid().amount().units(), "fish_raw is halved");
        assertEquals(3L, yield.oil().units());
    }

    @Test
    void oilAppearingFirstIsCapturedWithoutReordering() {
        FoodFishComposition.Yield yield = FoodFishComposition.evaluate(List.of(
                component(FISH_OIL, 7L),
                component(FISH_RAW, 20L)));
        assertEquals(7L, yield.oil().units());
        assertEquals(10L, yield.solid().amount().units(), "fish_raw still halved");
    }

    @Test
    void nonFishSolidPassesThroughUnhalved() {
        MaterialId solid = MaterialId.gt6Modern("some_solid");
        FoodFishComposition.Yield yield = FoodFishComposition.evaluate(List.of(component(solid, 4L)));
        assertEquals(solid, yield.solid().material());
        assertEquals(4L, yield.solid().amount().units());
        assertEquals(MaterialAmount.ONE_WHOLE, yield.oil());
    }

    @Test
    void leadingBoneWithoutOtherSolidBecomesTheSolid() {
        FoodFishComposition.Yield yield = FoodFishComposition.evaluate(List.of(component(BONE, 2L)));
        assertEquals(BONE, yield.solid().material());
        assertEquals(2L, yield.solid().amount().units());
    }

    @Test
    void vanillaTableHasTheFourMetadataFishAndIsImmutable() {
        // Every entry is pinned literally: a count plus two spot checks would let salmon and
        // tropical fish change identity or quantity unnoticed.
        var expected = new java.util.LinkedHashMap<NamespacedId, List<FoodFishComposition.Component>>();
        expected.put(NamespacedId.parse("minecraft:cod"), fish(2, 1, 9, 2));
        expected.put(NamespacedId.parse("minecraft:salmon"), fish(2, 1, 9, 4));
        expected.put(NamespacedId.parse("minecraft:tropical_fish"), fish(2, 1, 9, 1));
        expected.put(NamespacedId.parse("minecraft:pufferfish"), fish(1, 1, 3, 1));
        assertEquals(List.copyOf(expected.keySet()), List.copyOf(FoodFishComposition.vanilla().keySet()),
                "the vanilla table binds exactly these four fish, in this order");
        for (var entry : expected.entrySet()) {
            String where = entry.getKey().toString();
            assertEquals(entry.getValue(), FoodFishComposition.vanilla().get(entry.getKey()),
                "full component list for " + where + " (materials in order, then whole/frac amounts)");
        }
        assertThrows(UnsupportedOperationException.class,
                () -> FoodFishComposition.vanilla().put(NamespacedId.parse("minecraft:cake"), List.of()),
                "the vanilla table is unmodifiable");
    }

    /** Literal expectation built without calling the production {@code fish(...)} helper. */
    private static List<FoodFishComposition.Component> fish(
            long flesh, long fleshDenominator, long boneDenominator, long oil) {
        return List.of(
            new FoodFishComposition.Component(FISH_RAW,
                MaterialAmount.ofWholeFraction(flesh, fleshDenominator)),
            new FoodFishComposition.Component(BONE,
                MaterialAmount.ofWholeFraction(1, boneDenominator)),
            new FoodFishComposition.Component(FISH_OIL,
                MaterialAmount.ofWholeFraction(oil, 1)));
    }

}}
