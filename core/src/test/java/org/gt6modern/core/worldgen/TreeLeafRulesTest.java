// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayDeque;
import java.util.List;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.gt6modern.core.worldgen.OverworldTrees.Species.*;
import static org.gt6modern.core.worldgen.TreeLeafRules.Product.*;

class TreeLeafRulesTest {
    @Test void hazelFruitIsIndependentOfSaplingAndSticksAreFallbackOnly() {
        assertEquals(List.of(SAPLING, HAZELNUT), TreeLeafRules.drops(HAZEL, 0, rolls(0, 1)));
        assertEquals(List.of(STICK, HAZELNUT), TreeLeafRules.drops(HAZEL, 0, rolls(1, 0, 1)));
        assertEquals(List.of(), TreeLeafRules.drops(HAZEL, 0, rolls(1, 2, 2)));
    }
    @Test void coconutHasTwoWinningSaplingRollsAndIndependentFruit() {
        assertEquals(List.of(SAPLING, TreeLeafRules.Product.COCONUT), TreeLeafRules.drops(OverworldTrees.Species.COCONUT, 0, rolls(1, 1)));
        assertEquals(List.of(), TreeLeafRules.drops(OverworldTrees.Species.COCONUT, 0, rolls(2, 2)));
    }
    @Test void blueSpruceNeedsAnAdditionalOneInThreeRoll() {
        assertEquals(List.of(SAPLING), TreeLeafRules.drops(BLUESPRUCE, 0, rolls(0, 0)));
        assertEquals(List.of(), TreeLeafRules.drops(BLUESPRUCE, 0, rolls(0, 1)));
    }
    @Test void fortuneReducesDenominatorWithoutOverflow() {
        for (int fortune : new int[] {4, 31, Integer.MAX_VALUE}) {
            TreeLeafRules.drops(RUBBER, fortune, bound -> { assertEquals(5, bound); return 0; });
        }
    }
    private static IntUnaryOperator rolls(Integer... values) {
        var queue = new ArrayDeque<>(List.of(values));
        return bound -> {
            int value = queue.removeFirst();
            assertTrue(value >= 0 && value < bound);
            return value;
        };
    }
}
