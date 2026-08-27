// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Exact runtime-first definition for Loader_MultiTileEntities entry 32102. */
public final class BronzeDrumDefinition {
    public static final int LEGACY_ID = 32_102;
    public static final String MACHINE_ID = "gt6modern:machine/fluid_tank/32102";
    public static final long CAPACITY_MB = 64_000;
    // Base08Barrel derives this from Bronze's legacy melting point (1357 K) * 1.25.
    public static final long MAXIMUM_TEMPERATURE_KELVIN = 1_696;
    private BronzeDrumDefinition() { }

    public static boolean allows(FluidProperties fluid) {
        return fluid != null && !fluid.powerConducting() && !fluid.plasma() && !fluid.acid()
            && !fluid.magic() && fluid.temperatureKelvin() < MAXIMUM_TEMPERATURE_KELVIN;
    }

    public record FluidProperties(boolean powerConducting, boolean plasma, boolean acid,
                                  boolean magic, long temperatureKelvin) {
        public FluidProperties {
            if (temperatureKelvin < 0) throw new IllegalArgumentException("Negative fluid temperature");
        }
    }
}
