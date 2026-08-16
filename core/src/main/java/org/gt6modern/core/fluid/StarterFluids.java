// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.fluid;

/** The deliberately narrow water/steam identity set required by the first powered slice. */
public final class StarterFluids {
    public static final FluidId WATER = new FluidId("minecraft", "water");
    public static final FluidId STEAM = FluidId.gt6Modern("steam");

    /** GT6 and NeoForge fluid quantities are both represented as litres/millibuckets here. */
    public static final long MILLIBUCKETS_PER_LITRE = 1;

    private StarterFluids() {
    }
}
