// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.RecipeId;
import org.junit.jupiter.api.Test;

/** Constructor contract for {@link BasicProcessingPlan}: malformed-input rejection plus
 * per-field null-list / null-element / defensive-copy / immutability for all four lists. */
class BasicProcessingPlanTest {
    private static final MaterialFormStack ITEM =
        new MaterialFormStack(
            new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.INGOT), 1L);
    private static final FluidVolume FLUID =
        new FluidVolume(new FluidId("gt6modern", "water"), 1_000L);

    private static BasicProcessingPlan plan(
            List<MaterialFormStack> consumedItems,
            List<FluidVolume> consumedFluids,
            List<MaterialFormStack> pendingItems,
            List<FluidVolume> pendingFluids) {
        return new BasicProcessingPlan(RecipeId.gt6Modern("test/plan"), 1,
            consumedItems, consumedFluids, pendingItems, pendingFluids, 10L, 0L, false);
    }

    @Test
    void everyListRejectsNull() {
        assertThrows(NullPointerException.class,
                () -> plan(null, List.of(), List.of(), List.of()));
        assertThrows(NullPointerException.class,
                () -> plan(List.of(), null, List.of(), List.of()));
        assertThrows(NullPointerException.class,
                () -> plan(List.of(), List.of(), null, List.of()));
        assertThrows(NullPointerException.class,
                () -> plan(List.of(), List.of(), List.of(), null));
    }

    @Test
    void everyListRejectsNullElement() {
        assertThrows(IllegalArgumentException.class,
                () -> plan(Arrays.asList((MaterialFormStack) null), List.of(), List.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> plan(List.of(), Arrays.asList((FluidVolume) null), List.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> plan(List.of(), List.of(), Arrays.asList((MaterialFormStack) null), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> plan(List.of(), List.of(), List.of(), Arrays.asList((FluidVolume) null)));
    }

    @Test
    void itemListsAreDefensivelyCopiedAndImmutable() {
        List<MaterialFormStack> consumedSource = new ArrayList<>(List.of(ITEM));
        List<MaterialFormStack> pendingSource = new ArrayList<>(List.of(ITEM));
        BasicProcessingPlan plan = plan(consumedSource, List.of(), pendingSource, List.of());
        consumedSource.clear();
        pendingSource.clear();
        assertEquals(List.of(ITEM), plan.consumedItemInputs());
        assertEquals(List.of(ITEM), plan.pendingItemOutputs());
        assertThrows(UnsupportedOperationException.class,
                () -> plan.consumedItemInputs().add(ITEM));
        assertThrows(UnsupportedOperationException.class,
                () -> plan.pendingItemOutputs().add(ITEM));
    }

    @Test
    void fluidListsAreDefensivelyCopiedAndImmutable() {
        List<FluidVolume> consumedSource = new ArrayList<>(List.of(FLUID));
        List<FluidVolume> pendingSource = new ArrayList<>(List.of(FLUID));
        BasicProcessingPlan plan = plan(List.of(), consumedSource, List.of(), pendingSource);
        consumedSource.clear();
        pendingSource.clear();
        assertEquals(List.of(FLUID), plan.consumedFluidInputs());
        assertEquals(List.of(FLUID), plan.pendingFluidOutputs());
        assertThrows(UnsupportedOperationException.class,
                () -> plan.consumedFluidInputs().add(FLUID));
        assertThrows(UnsupportedOperationException.class,
                () -> plan.pendingFluidOutputs().add(FLUID));
    }

    @Test
    void scalarGuardsRejectInvalidInputs() {
        assertThrows(NullPointerException.class,
                () -> new BasicProcessingPlan(null, 1, List.of(), List.of(), List.of(), List.of(),
                        10L, 0L, false));
        assertThrows(IllegalArgumentException.class,
                () -> new BasicProcessingPlan(RecipeId.gt6Modern("test/plan"), 0,
                        List.of(), List.of(), List.of(), List.of(), 10L, 0L, false));
        assertThrows(IllegalArgumentException.class,
                () -> new BasicProcessingPlan(RecipeId.gt6Modern("test/plan"), 1,
                        List.of(), List.of(), List.of(), List.of(), 0L, 0L, false));
        assertThrows(IllegalArgumentException.class,
                () -> new BasicProcessingPlan(RecipeId.gt6Modern("test/plan"), 1,
                        List.of(), List.of(), List.of(), List.of(), 10L, -1L, false));
    }
}
