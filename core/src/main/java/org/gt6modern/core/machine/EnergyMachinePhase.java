// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Tick phases of an energy-producing/converting machine. */
public enum EnergyMachinePhase {
    /** No fuel and empty buffer; machine idle. */
    PAUSED,
    /** Buffer holds energy but no demand arrived this tick. */
    STORED,
    /** Energy emitted to a downstream packet receiver. */
    EMITTED,
    /** Production exceeded capacity; explicit loss recorded. */
    OVERFLOW_DISCARDED
}
