// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** The three transient server-tick samples of the pinned universal extender. */
public record ExtenderRedstoneState(int frontInput, int otherInput, int comparatorInput) {
    public static final ExtenderRedstoneState ZERO = new ExtenderRedstoneState(0, 0, 0);

    public ExtenderRedstoneState {
        requireSignal(frontInput);
        requireSignal(otherInput);
        requireSignal(comparatorInput);
    }

    /** The physical front emits the maximum from the other five physical faces. */
    public int weakOutput(boolean physicalFront) {
        return physicalFront ? otherInput : frontInput;
    }

    private static void requireSignal(int value) {
        if (value < 0 || value > 15) throw new IllegalArgumentException("Signal outside 0..15: " + value);
    }
}
