// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.RecipeId;
import org.junit.jupiter.api.Test;

/**
 * Constructor contract for {@link BasicProcessingPlan}: the malformed-input rejection
 * (CONVENTIONS §5) and the defensive-copy/immutability of its four list fields. The
 * planner only ever builds valid plans, so these rejection paths were previously unexercised.
 */
class BasicProcessingPlanTest {
    private static RecipeId id() {
        return RecipeId.gt6Modern("test");
    }

    private static BasicProcessingPlan plan(
            List<MaterialFormStack> consumedItems,
            int batchCount,
            long durationTicks,
            long energyUnitsPerTick) {
        return new BasicProcessingPlan(id(), batchCount, consumedItems, List.of(),
                List.of(), List.of(), durationTicks, energyUnitsPerTick, false);
    }

    @Test
    void validConstructionExposesValues() {
        BasicProcessingPlan plan = new BasicProcessingPlan(id(), 2, List.of(), List.of(),
                List.of(), List.of(), 5L, 8L, true);
        assertEquals(2, plan.batchCount());
        assertEquals(5L, plan.durationTicks());
        assertEquals(8L, plan.energyUnitsPerTick());
        assertTrue(plan.needsEmptyOutput());
        assertTrue(plan.consumedItemInputs().isEmpty());
        assertTrue(plan.pendingFluidOutputs().isEmpty());
    }

    @Test
    void nullRecipeIdIsRejected() {
        assertThrows(NullPointerException.class, () -> new BasicProcessingPlan(
                null, 1, List.of(), List.of(), List.of(), List.of(), 1L, 0L, false));
    }

    @Test
    void nonPositiveBatchCountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> plan(List.of(), 0, 1L, 0L));
        assertThrows(IllegalArgumentException.class, () -> plan(List.of(), -1, 1L, 0L));
    }

    @Test
    void nonPositiveDurationOrNegativeEnergyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> plan(List.of(), 1, 0L, 0L));
        assertThrows(IllegalArgumentException.class, () -> plan(List.of(), 1, -3L, 0L));
        assertThrows(IllegalArgumentException.class, () -> plan(List.of(), 1, 1L, -1L));
    }

    @Test
    void nullListIsRejected() {
        assertThrows(NullPointerException.class, () -> new BasicProcessingPlan(id(), 1,
                null, List.of(), List.of(), List.of(), 1L, 0L, false));
    }

    @Test
    void nullElementInListIsRejected() {
        List<MaterialFormStack> withNull = Arrays.asList((MaterialFormStack) null);
        assertThrows(IllegalArgumentException.class, () -> plan(withNull, 1, 1L, 0L));
    }

    @Test
    void listsAreDefensivelyCopiedAndImmutable() {
        List<MaterialFormStack> source = new ArrayList<>();
        BasicProcessingPlan plan = plan(source, 1, 1L, 0L);
        source.add(null); // mutating the source must not reach the plan
        assertTrue(plan.consumedItemInputs().isEmpty());
        assertThrows(UnsupportedOperationException.class,
                () -> plan.consumedItemInputs().add(null));
    }
}
