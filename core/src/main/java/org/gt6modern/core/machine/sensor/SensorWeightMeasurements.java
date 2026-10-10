// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import java.util.function.IntToDoubleFunction;

public final class SensorWeightMeasurements {
    private static final double MAX_WEIGHT_LIGHT_KG = 65535.0 / 1000.0;
    private static final double MAX_WEIGHT_MEDIUM_KG = 65535.0;
    private static final double MAX_WEIGHT_HEAVY_KG = 65535.0 * 1000.0;
    private static final double MAX_WEIGHT_SUPER_HEAVY_KG = 65535.0 * 1000000.0;
    private static final long MAX_VALUE = 65535L;

    private SensorWeightMeasurements() {
    }

    public static SensorReading reading(SensorMeasurementKind kind, double kg) {
        requireWeight(kind);
        double max = threshold(kind);
        double total = kg;
        if (total >= max) {
            total = max;
        }
        return new SensorReading(toValue(kind, total), MAX_VALUE);
    }

    public static SensorReading measure(SensorMeasurementKind kind, int slotCount, IntToDoubleFunction slotWeightKg) {
        requireWeight(kind);
        double max = threshold(kind);
        double total = 0;
        for (int i = 0; i < slotCount; i++) {
            total += slotWeightKg.applyAsDouble(i);
            if (total >= max) {
                break;
            }
        }
        if (total >= max) {
            total = max;
        }
        return new SensorReading(toValue(kind, total), MAX_VALUE);
    }

    private static void requireWeight(SensorMeasurementKind kind) {
        if (!kind.isWeightFamily()) {
            throw new IllegalArgumentException("Not a weight measurement kind: " + kind);
        }
    }

    private static double threshold(SensorMeasurementKind kind) {
        return switch (kind) {
            case WEIGHTOMETER_LIGHT -> MAX_WEIGHT_LIGHT_KG;
            case WEIGHTOMETER_MEDIUM -> MAX_WEIGHT_MEDIUM_KG;
            case WEIGHTOMETER_HEAVY -> MAX_WEIGHT_HEAVY_KG;
            case WEIGHTOMETER_SUPER_HEAVY -> MAX_WEIGHT_SUPER_HEAVY_KG;
            default -> throw new IllegalArgumentException("Not a weight measurement kind: " + kind);
        };
    }

    private static long toValue(SensorMeasurementKind kind, double kg) {
        return switch (kind) {
            case WEIGHTOMETER_LIGHT -> (long) (kg * 1000);
            case WEIGHTOMETER_MEDIUM -> (long) kg;
            case WEIGHTOMETER_HEAVY -> (long) (kg / 1000);
            case WEIGHTOMETER_SUPER_HEAVY -> (long) (kg / 1000000);
            default -> throw new IllegalArgumentException("Not a weight measurement kind: " + kind);
        };
    }
}
