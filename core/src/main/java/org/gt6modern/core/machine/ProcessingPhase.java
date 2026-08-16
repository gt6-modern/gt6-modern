// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Observable lifecycle phases for one item-processing machine. */
public enum ProcessingPhase {
    IDLE,
    PROCESSING,
    OUTPUT_BLOCKED
}
