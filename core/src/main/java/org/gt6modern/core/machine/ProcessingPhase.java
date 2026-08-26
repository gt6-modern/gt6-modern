// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Observable lifecycle phases for one item-processing machine. */
public enum ProcessingPhase {
    IDLE,
    PROCESSING,
    /** Work is complete but a machine-specific completion condition has not yet occurred. */
    AWAITING_COMPLETION,
    OUTPUT_BLOCKED
}
