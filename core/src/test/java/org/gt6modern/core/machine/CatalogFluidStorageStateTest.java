// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CatalogFluidStorageState}: insert/extract/restore, capacity
 * clamping, identity locking, keeps-filter retention (isolated from the contents lock),
 * simulation and fail-closed restore validation. */
class CatalogFluidStorageStateTest {
    private static final CatalogFluidStorageDefinition PLAIN =
        new CatalogFluidStorageDefinition(1, 1000L, 500L,
            false, false, false, false, false, false, false);
    private static final CatalogFluidStorageDefinition FILTERING =
        new CatalogFluidStorageDefinition(2, 1000L, 500L,
            false, false, false, false, false, false, true);

    private static CeramicJugFluid fluid(String path, long amount) {
        return fluid(path, amount, false);
    }

    private static CeramicJugFluid fluid(String path, long amount, boolean acid) {
        return new CeramicJugFluid(new FluidId("gt6modern", path), amount,
            CeramicJugFluid.Phase.LIQUID, acid, false, false, false, 300L, "c:" + path);
    }

    @Test
    void insertWithinCapacityAndClamp() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        assertEquals(300L, state.insert(fluid("water", 300), false, false));
        assertEquals(300L, state.contents().orElseThrow().amountMb());
        assertEquals(700L, state.insert(fluid("water", 900), false, false));
        assertEquals(1000L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void insertRejectsDifferentIdentityAndUnacceptedFluid() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN); // acidProof=false
        state.insert(fluid("water", 300), false, false);
        assertEquals(0L, state.insert(fluid("lava", 100), false, false));
        assertEquals(300L, state.contents().orElseThrow().amountMb());
        assertEquals(0L, state.insert(fluid("acid", 100, true), false, false));
    }

    @Test
    void insertSimulateDoesNotMutate() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        assertEquals(500L, state.insert(fluid("water", 500), false, true));
        assertTrue(state.contents().isEmpty());
    }

    @Test
    void extractPartialThenFullDrainThenEmpty() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        state.insert(fluid("water", 300), false, false);
        assertEquals(100L, state.extract(100, false));
        assertEquals(200L, state.contents().orElseThrow().amountMb());
        assertEquals(200L, state.extract(200, false));
        assertTrue(state.contents().isEmpty());
        assertEquals(0L, state.extract(50, false));
        assertEquals(0L, state.extract(0, false));
    }

    @Test
    void extractSimulateDoesNotMutate() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        state.insert(fluid("water", 300), false, false);
        assertEquals(100L, state.extract(100, true));
        assertEquals(300L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void filteringContainerLocksIdentityAfterFullDrain() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(FILTERING);
        state.insert(fluid("water", 300), false, false);
        assertEquals(300L, state.extract(300, false));
        assertTrue(state.contents().isEmpty());
        // contents are empty: only the retained filter can reject the new identity here.
        assertEquals(0L, state.insert(fluid("lava", 100), false, false));
        assertEquals(100L, state.insert(fluid("water", 100), false, false));
    }

    @Test
    void restoreRetainsFilterOnlyWhenDefinitionKeepsIt() {
        CatalogFluidStorageState filtering = new CatalogFluidStorageState(FILTERING);
        filtering.restore(fluid("water", 500), false);
        assertEquals(500L, filtering.contents().orElseThrow().amountMb());
        filtering.extract(500, false);
        assertEquals(0L, filtering.insert(fluid("lava", 10), false, false));
        assertEquals(10L, filtering.insert(fluid("water", 10), false, false));

        CatalogFluidStorageState explicit = new CatalogFluidStorageState(FILTERING);
        explicit.restore(fluid("water", 500), fluid("water", 1), false);
        explicit.extract(500, false);
        assertEquals(0L, explicit.insert(fluid("lava", 10), false, false));

        assertThrows(IllegalArgumentException.class,
                () -> new CatalogFluidStorageState(FILTERING)
                        .restore(fluid("water", 500), fluid("lava", 1), false));
        assertThrows(IllegalArgumentException.class,
                () -> new CatalogFluidStorageState(FILTERING)
                        .restore(fluid("water", 500), fluid("water", 2), false));
        assertThrows(IllegalArgumentException.class,
                () -> new CatalogFluidStorageState(PLAIN)
                        .restore(fluid("water", 500), fluid("water", 1), false));
    }

    @Test
    void restoreValidatesContents() {
        CatalogFluidStorageState state = new CatalogFluidStorageState(PLAIN);
        assertThrows(IllegalArgumentException.class, () -> state.restore(fluid("water", 2000), false));
        assertThrows(IllegalArgumentException.class, () -> state.restore(fluid("acid", 100, true), false));
        state.restore(fluid("water", 500), false);
        assertEquals(500L, state.contents().orElseThrow().amountMb());
    }

    @Test
    void definitionIsRequired() {
        assertThrows(NullPointerException.class, () -> new CatalogFluidStorageState(null));
    }
}
