// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import org.gt6modern.core.machine.sensor.SensorReading;

/** Read-only legacy-scaled projection of the Brass pipe's real transfer window. */
public final class BrassItemPipeProgress {
    private BrassItemPipeProgress() {}

    public static SensorReading reading(long counterWindow, int transfers, int capacity, long gameTime) {
        long currentTransfers = counterWindow == Math.floorDiv(gameTime, 20) ? transfers : 0L;
        return new SensorReading(currentTransfers * 64L, capacity * 64L);
    }
}
