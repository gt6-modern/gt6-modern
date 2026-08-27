// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Exact catalog identities and material-derived limits of the legacy gas cylinders. */
public record BarometerGasCylinderDefinition(
    int legacyId,
    String id,
    long maximumTemperatureKelvin,
    boolean acidProof,
    boolean magicProof
) {
    public static final long CAPACITY_MB = 8_000;

    // Loader_MultiTileEntities.java:2101-2104; each temperature is material melting point - 50 K.
    public static final BarometerGasCylinderDefinition STEEL =
        new BarometerGasCylinderDefinition(32055, "gt6:barometer_gas_cylinder_steel", 1_996, false, false);
    public static final BarometerGasCylinderDefinition STAINLESS_STEEL =
        new BarometerGasCylinderDefinition(32056, "gt6:barometer_gas_cylinder_stainless_steel", 950, true, false);
    public static final BarometerGasCylinderDefinition TUNGSTEN =
        new BarometerGasCylinderDefinition(32057, "gt6:barometer_gas_cylinder_tungsten", 3_645, true, true);
    public static final BarometerGasCylinderDefinition TANTALUM_HAFNIUM_CARBIDE =
        new BarometerGasCylinderDefinition(32078, "gt6:barometer_gas_cylinder_tantalum_hafnium_carbide", 4_213, false, true);

    public BarometerGasCylinderDefinition {
        if (legacyId <= 0 || id == null || id.isBlank() || maximumTemperatureKelvin <= 0) {
            throw new IllegalArgumentException("Invalid barometer gas cylinder definition");
        }
    }

    public static List<BarometerGasCylinderDefinition> all() {
        return List.of(STEEL, STAINLESS_STEEL, TUNGSTEN, TANTALUM_HAFNIUM_CARBIDE);
    }

    public static Optional<BarometerGasCylinderDefinition> byLegacyId(int legacyId) {
        return all().stream().filter(definition -> definition.legacyId == legacyId).findFirst();
    }

    /** Legacy TileEntityBase08FluidContainer#isFluidAllowed, expressed without platform types. */
    public boolean allows(FluidProperties fluid) {
        Objects.requireNonNull(fluid, "fluid");
        return !fluid.powerConducting()
            && fluid.gas()
            && !fluid.plasma()
            && (acidProof || !fluid.acid())
            && (magicProof || !fluid.magic())
            && fluid.temperatureKelvin() <= maximumTemperatureKelvin;
    }

    public record FluidProperties(
        boolean gas,
        boolean powerConducting,
        boolean acid,
        boolean plasma,
        boolean magic,
        long temperatureKelvin
    ) {
        public FluidProperties {
            if (temperatureKelvin <= 0) throw new IllegalArgumentException("Fluid temperature must be positive");
        }
    }
}
