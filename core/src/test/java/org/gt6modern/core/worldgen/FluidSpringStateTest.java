// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class FluidSpringStateTest {
    @Test void legacyCadenceAndRollsAreLiteral() {
        FluidSpringState state = new FluidSpringState(OverworldFluidSprings.springs().getFirst());
        assertFalse(state.tick(0, false, () -> 0));
        assertFalse(state.tick(1, true, () -> 0));
        assertTrue(state.tick(21, false, () -> 7));
        assertTrue(state.active());
        assertFalse(state.tick(22, false, () -> 1));
        assertTrue(state.tick(23, true, () -> 0)); // active never resets under liquid
    }

    @Test void strictSnapshotIsAtomicAndCatalogLocked() {
        FluidSpringState state = new FluidSpringState(NetherLavaSprings.LAVA);
        FluidSpringState.Snapshot original = state.snapshot();
        assertThrows(IllegalArgumentException.class, () -> state.load(
            new FluidSpringState.Snapshot(2, original.springId(), original.fluidId(), original.payloadMb(), true),
            java.util.List.of(NetherLavaSprings.LAVA)));
        assertFalse(state.active());
        assertThrows(IllegalArgumentException.class, () -> state.load(
            new FluidSpringState.Snapshot(1, original.springId(), original.fluidId(), 600, true),
            java.util.List.of(NetherLavaSprings.LAVA)));
        assertFalse(state.active());
    }
}
