// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.control;

import org.gt6modern.core.machine.sensor.SensorReading;

/** Bounded legacy control contract. No inventory, USB payload, energy, or remote activation. */
public interface MachineControlPort {
    enum Feature { RUNNING, ON_OFF, MODE, PROGRESS }
    default boolean supports(Feature feature) { return false; }
    default boolean runningPossible() { return false; }
    default boolean runningPassively() { return false; }
    default boolean runningActively() { return false; }
    default boolean runningSuccessfully() { return false; }
    default boolean on() { return false; }
    /** Returns resulting state, NOT whether a mutation succeeded. */
    default boolean setOn(boolean on) { return false; }
    default int mode() { return 0; }
    /** Returns resulting mode. Inputs follow the legacy 0..15 selector contract. */
    default int setMode(int mode) { return 0; }
    /** Immutable value copy; platform capability context supplies the access side. */
    default SensorReading progress() { return SensorReading.ZERO; }
}
