// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Objects;
import org.gt6modern.core.form.MaterialFormStack;

/** State and one-shot outputs produced by one state-machine tick. */
public record ProcessingTickResult(
    ProcessingTickEvent event,
    ProcessingStateSnapshot state,
    List<MaterialFormStack> completedOutputs
) {
    public ProcessingTickResult {
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(completedOutputs, "completedOutputs");
        completedOutputs = List.copyOf(completedOutputs);
        if (event == ProcessingTickEvent.COMPLETED) {
            if (completedOutputs.isEmpty() || state.phase() != ProcessingPhase.IDLE) {
                throw new IllegalArgumentException("Completion must emit outputs and become idle");
            }
        } else if (!completedOutputs.isEmpty()) {
            throw new IllegalArgumentException("Only completion may emit outputs");
        }
    }
}
