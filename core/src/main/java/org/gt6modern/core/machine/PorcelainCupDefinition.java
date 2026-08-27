// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fluid.FluidPhase;

/**
 * Exact non-rendering contract of legacy ID 32739.
 *
 * <p>Provenance: {@code Loader_MultiTileEntities.java:2094} and
 * {@code TileEntityBase08FluidContainer#isFluidAllowed}. Rain scheduling, food effects and
 * world interaction are deliberately platform boundaries; this definition only makes their
 * eligibility and fixed quantities observable.</p>
 */
public record PorcelainCupDefinition(
    int legacyId,
    long capacityMb,
    long maximumTemperatureKelvin,
    boolean liquidProof,
    boolean gasProof,
    boolean acidProof,
    boolean plasmaProof,
    boolean magicProof
) {
    public static final long CAPACITY_MB = 250;
    public static final long DRINK_AMOUNT_MB = 250;
    // MT.Porcelain.heat(1800), used directly by Loader_MultiTileEntities.java:2094.
    public static final PorcelainCupDefinition PORCELAIN_CUP = new PorcelainCupDefinition(
        32739, CAPACITY_MB, 1_800, true, false, false, false, true
    );

    public PorcelainCupDefinition {
        if (legacyId <= 0 || capacityMb <= 0 || maximumTemperatureKelvin <= 0) {
            throw new IllegalArgumentException("Invalid porcelain cup definition");
        }
    }

    /** The legacy cup accepts tap/funnel input only on its top face. */
    public boolean allowsTapFillFromTop(boolean topFace) {
        return topFace;
    }

    /** The cup inherits rain filling and permits drinking from every face. */
    public boolean canFillWithRain() { return true; }
    public boolean canDrinkFromSide(boolean ignoredSide) { return true; }

    /** Pure equivalent of the inherited legacy proof and temperature filter. */
    public boolean allows(FluidProperties fluid) {
        Objects.requireNonNull(fluid, "fluid");
        return !fluid.powerConducting()
            && fluid.phase() == FluidPhase.LIQUID
            && liquidProof
            && (acidProof || !fluid.acid())
            && (plasmaProof || !fluid.plasma())
            && (magicProof || !fluid.magic())
            && fluid.temperatureKelvin() <= maximumTemperatureKelvin;
    }

    public record FluidProperties(
        FluidPhase phase,
        boolean powerConducting,
        boolean acid,
        boolean plasma,
        boolean magic,
        long temperatureKelvin
    ) {
        public FluidProperties {
            Objects.requireNonNull(phase, "phase");
            if (temperatureKelvin <= 0) throw new IllegalArgumentException("Fluid temperature must be positive");
        }
    }
}
