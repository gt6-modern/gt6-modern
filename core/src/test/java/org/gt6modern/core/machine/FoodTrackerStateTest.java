// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class FoodTrackerStateTest {
    @Test
    void allSixCountersSaturateAndRoundTripWithoutIntegerOverflow() {
        var state = new FoodTrackerState();
        state.change(new FoodTrackerState.Values(10, 20, 30, 40, 50, 60));
        var saved = state.snapshot();
        assertEquals(new FoodTrackerState.Values(10, 20, 30, 40, 50, 60), saved);
        state.change(new FoodTrackerState.Values(Integer.MAX_VALUE, -40, 200, -41, 1, 100));
        assertEquals(new FoodTrackerState.Values(127, 0, 127, 0, 51, 127), state.snapshot());
        state.restore(saved);
        assertEquals(saved, state.snapshot());
        assertThrows(IllegalArgumentException.class,
            () -> state.restore(new FoodTrackerState.Values(128, 0, 0, 0, 0, 0)));
        assertEquals(saved, state.snapshot());
    }

    @Test
    void onlyFiveCountersDecayAtOneHundredTickBoundary() {
        var state = new FoodTrackerState();
        var saved = new FoodTrackerState.Values(10, 20, 30, 40, 0, 60);
        state.restore(saved);
        state.decay(50);
        assertEquals(saved, state.snapshot());
        state.decay(100);
        assertEquals(new FoodTrackerState.Values(9, 19, 29, 39, 0, 60), state.snapshot());
    }
}
