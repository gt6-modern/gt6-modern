// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

/** Host values made available to deterministic cover evaluation without platform types. */
public record AttachmentMetrics(
    long stored,
    long capacity,
    long progress,
    long maximumProgress,
    boolean running,
    int redstoneInput,
    long worldTime,
    boolean runningPossible,
    boolean runningActively,
    boolean runningPassively,
    boolean runningSuccessfully,
    boolean switchedOn,
    int selectedMode,
    int conductedRedstoneInput,
    boolean exposedToAir,
    boolean raining
) {
    public AttachmentMetrics {
        if (stored < 0 || capacity < 0 || stored > capacity || progress < 0
                || maximumProgress < 0 || progress > maximumProgress
                || redstoneInput < 0 || redstoneInput > 15 || worldTime < 0
                || selectedMode < 0 || selectedMode > 15
                || conductedRedstoneInput < 0 || conductedRedstoneInput > 15) {
            throw new IllegalArgumentException("Invalid attachment host metrics");
        }
    }

    public AttachmentMetrics(
        long stored,
        long capacity,
        long progress,
        long maximumProgress,
        boolean running,
        int redstoneInput,
        long worldTime
    ) {
        this(
            stored, capacity, progress, maximumProgress, running, redstoneInput, worldTime,
            running, running, running, false, running, 0, redstoneInput, false, false
        );
    }

    public AttachmentMetrics withSelectedMode(int mode) {
        return new AttachmentMetrics(
            stored, capacity, progress, maximumProgress, running, redstoneInput, worldTime,
            runningPossible, runningActively, runningPassively, runningSuccessfully,
            switchedOn, mode, conductedRedstoneInput, exposedToAir, raining
        );
    }
}
