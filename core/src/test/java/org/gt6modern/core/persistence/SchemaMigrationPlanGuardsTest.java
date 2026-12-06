// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Guard coverage for {@link SchemaMigrationPlan} that the existing behavioural test does not
 * reach: builder argument validation, null handling on migrate, and a hook returning null. */
class SchemaMigrationPlanGuardsTest {
    private record State(int version, String value) {}

    @Test
    void builderRejectsNonPositiveCurrentVersionAndNullReader() {
        assertThrows(IllegalArgumentException.class, () -> SchemaMigrationPlan.builder(0, State::version));
        assertThrows(IllegalArgumentException.class, () -> SchemaMigrationPlan.builder(-2, State::version));
        assertThrows(NullPointerException.class, () -> SchemaMigrationPlan.<State>builder(1, null));
    }

    @Test
    void stepRejectsSourcesOutsideOneToCurrentMinusOne() {
        var builder = SchemaMigrationPlan.<State>builder(3, State::version);
        assertThrows(IllegalArgumentException.class, () -> builder.step(0, state -> state));
        assertThrows(IllegalArgumentException.class, () -> builder.step(3, state -> state));
        assertThrows(IllegalArgumentException.class, () -> builder.step(4, state -> state));
        assertThrows(NullPointerException.class, () -> builder.step(1, null));
    }

    @Test
    void migrateRejectsNullStateAndNullHookResult() {
        var plan = SchemaMigrationPlan.<State>builder(2, State::version)
                .step(1, state -> null)
                .build();
        assertThrows(NullPointerException.class, () -> plan.migrate(null));
        assertThrows(NullPointerException.class, () -> plan.migrate(new State(1, "x")));
    }

    @Test
    void planExposesItsCurrentVersionAndIgnoresStepsAddedAfterBuild() {
        var builder = SchemaMigrationPlan.<State>builder(4, State::version);
        builder.step(1, state -> new State(2, state.value() + "-v2"));
        var plan = builder.step(2, state -> new State(3, state.value() + "-v3")).build();
        // A step added after build() must not leak into the already-built plan.
        builder.step(3, state -> new State(4, state.value() + "-v4"));
        assertEquals(4, plan.currentVersion());
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> plan.migrate(new State(1, "a")),
                "the built plan keeps only the hooks it captured, so it has no 3->4 hook");
        assertEquals("No migration hook from schema 3 to 4", failure.getMessage());
    }
}
