// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

/** Stable identities for the deliberately narrow fluid-processing starter set. */
public final class StarterFluids {
    public static final FluidId WATER = new FluidId("minecraft", "water");
    public static final FluidId STEAM = FluidId.gt6Modern("steam");
    public static final FluidId DISTILLED_WATER = FluidId.gt6Modern("distilled_water");
    public static final FluidId MOLTEN_COPPER = FluidId.gt6Modern("molten_copper");
    public static final FluidId MOLTEN_TIN = FluidId.gt6Modern("molten_tin");
    public static final FluidId MOLTEN_BRONZE = FluidId.gt6Modern("molten_bronze");

    /** GT6 and NeoForge fluid quantities are both represented as litres/millibuckets here. */
    public static final long MILLIBUCKETS_PER_LITRE = 1;

    private StarterFluids() {
    }
}
