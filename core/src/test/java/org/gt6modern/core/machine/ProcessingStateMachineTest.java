// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.junit.jupiter.api.Test;

class ProcessingStateMachineTest {
    private static final ProcessingRecipe COPPER = StarterProcessingRecipes.COPPER_ORE;

    @Test
    void startsAndAdvancesDeterministically() {
        ProcessingStateMachine machine = new ProcessingStateMachine();

        assertTrue(machine.tryStart(COPPER, COPPER.input()));
        ProcessingStateSnapshot started = machine.state();
        ProcessingTickResult firstTick = machine.tick(true, true);

        assertEquals(ProcessingPhase.PROCESSING, started.phase());
        assertEquals(COPPER.id(), started.selectedRecipeId().orElseThrow());
        assertEquals(0, started.progressTicks());
        assertEquals(ProcessingTickEvent.PROGRESSED, firstTick.event());
        assertEquals(1, firstTick.state().progressTicks());
        assertEquals(List.of(), firstTick.completedOutputs());
    }

    @Test
    void pausesWithoutWorkAndRejectsASecondStart() {
        ProcessingStateMachine machine = new ProcessingStateMachine();
        assertTrue(machine.tryStart(COPPER, COPPER.input()));

        assertEquals(ProcessingTickEvent.PAUSED, machine.tick(false, true).event());
        assertEquals(0, machine.state().progressTicks());
        assertThrows(IllegalStateException.class, () -> machine.tryStart(COPPER, COPPER.input()));
    }

    @Test
    void completesAndEmitsOutputsExactlyOnce() {
        ProcessingStateMachine machine = new ProcessingStateMachine();
        assertTrue(machine.tryStart(COPPER, COPPER.input()));

        ProcessingTickResult result = runToFinalTick(machine, true);

        assertEquals(ProcessingTickEvent.COMPLETED, result.event());
        assertEquals(COPPER.outputs(), result.completedOutputs());
        assertEquals(ProcessingPhase.IDLE, machine.state().phase());
        assertEquals(List.of(), machine.tick(true, true).completedOutputs());
    }

    @Test
    void holdsBufferedOutputsWhenDestinationIsBlocked() {
        ProcessingStateMachine machine = new ProcessingStateMachine();
        assertTrue(machine.tryStart(COPPER, COPPER.input()));

        ProcessingTickResult blocked = runToFinalTick(machine, false);
        ProcessingTickResult stillBlocked = machine.tick(true, false);
        ProcessingTickResult completed = machine.tick(true, true);

        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, blocked.event());
        assertEquals(ProcessingPhase.OUTPUT_BLOCKED, blocked.state().phase());
        assertEquals(COPPER.durationTicks(), blocked.state().progressTicks());
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, stillBlocked.event());
        assertEquals(List.of(), stillBlocked.completedOutputs());
        assertEquals(COPPER.outputs(), completed.completedOutputs());
        assertEquals(ProcessingPhase.IDLE, completed.state().phase());
    }

    @Test
    void snapshotRecoveryRetainsProgressAndDoesNotRestartInput() {
        ProcessingStateMachine original = new ProcessingStateMachine();
        assertTrue(original.tryStart(COPPER, COPPER.input()));
        for (int tick = 0; tick < 37; tick++) {
            original.tick(true, true);
        }

        ProcessingStateMachine restored = ProcessingStateMachine.restore(original.state());

        assertEquals(37, restored.state().progressTicks());
        assertThrows(IllegalStateException.class, () -> restored.tryStart(COPPER, COPPER.input()));
        ProcessingTickResult result = runRemainingTicks(restored, true);
        assertEquals(ProcessingTickEvent.COMPLETED, result.event());
        assertEquals(COPPER.outputs(), result.completedOutputs());
    }

    @Test
    void insufficientOrWrongInputDoesNotStart() {
        ProcessingStateMachine machine = new ProcessingStateMachine();
        MaterialFormStack insufficient = new MaterialFormStack(COPPER.input().variant(), 1);
        ProcessingRecipe needsTwo = new ProcessingRecipe(
            COPPER.id(),
            COPPER.recipeMapId(),
            new MaterialFormStack(COPPER.input().variant(), 2),
            COPPER.outputs(),
            COPPER.durationTicks(),
            COPPER.requiredPower()
        );

        assertFalse(machine.tryStart(needsTwo, insufficient));
        assertFalse(
            machine.tryStart(COPPER, StarterProcessingRecipes.IRON_ORE.input())
        );
        assertEquals(ProcessingPhase.IDLE, machine.state().phase());
    }

    @Test
    void parallelBatchScalesOnlyWorkAndDeterministicOutputs() {
        ProcessingStateMachine machine = new ProcessingStateMachine();
        MaterialFormStack fourInputs = new MaterialFormStack(COPPER.input().variant(), 4);

        assertTrue(machine.tryStart(COPPER, fourInputs, 4));
        assertEquals(COPPER.durationTicks() * 4, machine.state().durationTicks());
        assertEquals(COPPER.outputs().getFirst().itemCount() * 4,
            machine.state().pendingOutputs().getFirst().itemCount());
        assertFalse(new ProcessingStateMachine().tryStart(COPPER, fourInputs, 5));
    }

    @Test
    void completedWorkWaitsForExplicitCompletionSignalWithoutReplay() {
        ProcessingStateMachine machine = new ProcessingStateMachine();
        assertTrue(machine.tryStart(COPPER, COPPER.input()));
        for (long tick = 0; tick < COPPER.durationTicks(); tick++) {
            machine.tick(true, true, false);
        }
        assertEquals(ProcessingPhase.AWAITING_COMPLETION, machine.state().phase());
        assertEquals(ProcessingTickEvent.PAUSED, machine.tick(true, true, false).event());

        ProcessingStateMachine restored = ProcessingStateMachine.restore(machine.state());
        assertEquals(ProcessingTickEvent.COMPLETED, restored.tick(true, true, true).event());
        assertEquals(ProcessingTickEvent.IDLE, restored.tick(true, true, true).event());
    }

    @Test
    void rejectsMalformedSnapshots() {
        MaterialFormStack output = COPPER.outputs().getFirst();
        assertThrows(IllegalArgumentException.class, () -> new ProcessingStateSnapshot(
            ProcessingPhase.PROCESSING,
            java.util.Optional.of(COPPER.id()),
            List.of(output),
            COPPER.durationTicks(),
            COPPER.durationTicks()
        ));
        assertThrows(IllegalArgumentException.class, () -> new ProcessingStateSnapshot(
            ProcessingPhase.OUTPUT_BLOCKED,
            java.util.Optional.of(COPPER.id()),
            List.of(output),
            1,
            COPPER.durationTicks()
        ));
    }

    private static ProcessingTickResult runToFinalTick(
        ProcessingStateMachine machine,
        boolean outputsFit
    ) {
        ProcessingTickResult result = null;
        for (long tick = 0; tick < COPPER.durationTicks(); tick++) {
            result = machine.tick(true, tick + 1 == COPPER.durationTicks() && outputsFit);
        }
        return result;
    }

    private static ProcessingTickResult runRemainingTicks(
        ProcessingStateMachine machine,
        boolean outputsFit
    ) {
        ProcessingTickResult result = null;
        while (machine.state().phase() == ProcessingPhase.PROCESSING) {
            boolean finalTick = machine.state().progressTicks() + 1 == machine.state().durationTicks();
            result = machine.tick(true, finalTick && outputsFit);
        }
        return result;
    }
}
