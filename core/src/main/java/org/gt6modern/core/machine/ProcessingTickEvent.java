// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.machine;

/** The externally relevant result of one deterministic machine tick. */
public enum ProcessingTickEvent {
    IDLE,
    PAUSED,
    PROGRESSED,
    OUTPUT_BLOCKED,
    COMPLETED
}
