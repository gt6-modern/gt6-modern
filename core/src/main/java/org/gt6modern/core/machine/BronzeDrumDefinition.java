// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Runtime definitions for the first Bronze, Invar and Stainless Steel metal drums. */
public final class BronzeDrumDefinition {
    public static final int LEGACY_ID = 32_102;
    public static final String MACHINE_ID = "gt6modern:machine/fluid_tank/32102";
    public static final long CAPACITY_MB = 64_000;
    // Base08Barrel derives this from Bronze's legacy melting point (1357 K) * 1.25.
    public static final long MAXIMUM_TEMPERATURE_KELVIN = 1_696;
    // MT1655/1754/1759 recursive factory chain gives Invar1916K and StainlessSteel1943K.
    public static final Definition INVAR = new Definition(32_064, "invar", 2_395, false);
    public static final Definition STAINLESS_STEEL = new Definition(32_716, "stainless_steel", 2_428, true);
    public static final Definition BRONZE = new Definition(LEGACY_ID, "bronze", MAXIMUM_TEMPERATURE_KELVIN, false);
    private BronzeDrumDefinition() { }

    public static boolean allows(FluidProperties fluid) {
        return BRONZE.allows(fluid);
    }

    public static Definition forLegacyId(int legacyId) {
        return switch (legacyId) {
            case LEGACY_ID -> BRONZE;
            case 32_064 -> INVAR;
            case 32_716 -> STAINLESS_STEEL;
            default -> throw new IllegalArgumentException("Not a runtime metal drum: " + legacyId);
        };
    }

    public record Definition(int legacyId, String materialId, long maximumTemperatureKelvin,
                             boolean acidProof) {
        public Definition {
            if (materialId == null || materialId.isBlank() || maximumTemperatureKelvin <= 0) {
                throw new IllegalArgumentException("Invalid metal drum definition");
            }
        }
        public boolean allows(FluidProperties fluid) {
            return fluid != null && !fluid.powerConducting() && !fluid.plasma()
                && (acidProof || !fluid.acid()) && !fluid.magic()
                && fluid.temperatureKelvin() < maximumTemperatureKelvin;
        }
    }

    public record FluidProperties(boolean powerConducting, boolean plasma, boolean acid,
                                  boolean magic, long temperatureKelvin) {
        public FluidProperties {
            if (temperatureKelvin < 0) throw new IllegalArgumentException("Negative fluid temperature");
        }
    }
}
