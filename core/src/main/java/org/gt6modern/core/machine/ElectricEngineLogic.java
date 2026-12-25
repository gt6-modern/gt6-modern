// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Pinned MultiTileEntityEngineElectric's independent, paid single-pulse piston cycle. */
public final class ElectricEngineLogic {
    private ElectricEngineLogic() {}

    public record State(int sourceMode, int piston, boolean active) {
        public State {
            if (sourceMode < 0 || sourceMode > 31 || piston < 0 || piston > 3)
                throw new IllegalArgumentException("Invalid electric engine source state");
        }
    }

    public static State initial() {
        return new State(15, 0, false);
    }

    public record Pulse(State state, long remainingEnergy, long signedOutput) {}

    /**
     * Natural instance timer advances independently of energy. Prior active state,
     * not the availability of a receiver, moves the piston at the source boundary.
     */
    public static Pulse tick(State previous, long storage, long ratedInput, long ratedOutput, long timer) {
        int speed = previous.sourceMode();
        int piston = previous.piston();
        if (previous.active() && timer % (32 - speed) == 0) piston = (piston + 1) & 3;
        long input = (ratedInput * (speed + 1) + 15) / 16;
        long output = ratedOutput * (speed + 1) / 16;
        boolean active = storage >= input;
        return new Pulse(new State(speed, piston, active),
            active ? storage - input : storage, active ? (piston > 1 ? -output : output) : 0);
    }
}
