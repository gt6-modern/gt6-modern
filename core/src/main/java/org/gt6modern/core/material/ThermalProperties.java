// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

/** Exact Kelvin phase boundaries carried forward where the first slice needs them. */
public record ThermalProperties(long meltingPointKelvin, long boilingPointKelvin) {
    public ThermalProperties {
        if (meltingPointKelvin <= 0) {
            throw new IllegalArgumentException("Melting point must be positive");
        }
        if (boilingPointKelvin <= meltingPointKelvin) {
            throw new IllegalArgumentException("Boiling point must exceed melting point");
        }
    }
}
