// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

/**
 * One container-backed sensor sample: the measured value plus its reference
 * maximum, both already expressed in the sensor family's own unit.
 *
 * <p>Plain long carrier only; it performs no conversion and holds no
 * world/platform references, keeping this package Minecraft-free.</p>
 */
public record SensorReading(long value, long max) {
    public static final SensorReading ZERO = new SensorReading(0L, 0L);
}
