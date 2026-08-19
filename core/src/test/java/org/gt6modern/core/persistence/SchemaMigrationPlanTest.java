// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SchemaMigrationPlanTest {
    @Test
    void appliesEveryVersionHookInOrder() {
        SchemaMigrationPlan<State> plan = SchemaMigrationPlan.<State>builder(
            3,
            State::version
        )
            .step(1, state -> new State(2, state.value() + "-v2"))
            .step(2, state -> new State(3, state.value() + "-v3"))
            .build();

        assertEquals(new State(3, "start-v2-v3"), plan.migrate(new State(1, "start")));
        State current = new State(3, "current");
        assertSame(current, plan.migrate(current));
    }

    @Test
    void rejectsUnsupportedMissingAndSkippingSchemas() {
        SchemaMigrationPlan<State> missing = SchemaMigrationPlan.<State>builder(
            3,
            State::version
        )
            .step(2, state -> new State(3, state.value()))
            .build();
        assertThrows(IllegalArgumentException.class, () -> missing.migrate(new State(1, "x")));
        assertThrows(IllegalArgumentException.class, () -> missing.migrate(new State(0, "x")));
        assertThrows(IllegalArgumentException.class, () -> missing.migrate(new State(4, "x")));

        SchemaMigrationPlan<State> skipping = SchemaMigrationPlan.<State>builder(
            3,
            State::version
        )
            .step(1, state -> new State(3, state.value()))
            .build();
        assertThrows(IllegalStateException.class, () -> skipping.migrate(new State(1, "x")));
    }

    @Test
    void rejectsDuplicateHooks() {
        SchemaMigrationPlan.Builder<State> builder = SchemaMigrationPlan.builder(
            2,
            State::version
        );
        builder.step(1, state -> new State(2, state.value()));
        assertThrows(
            IllegalArgumentException.class,
            () -> builder.step(1, state -> new State(2, state.value()))
        );
    }

    private record State(int version, String value) {
    }
}
