// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.fluid;

/** Semantic tags required by the deliberately narrow Phase 6 fluid batch. */
public final class FluidTags {
    public static final FluidTag WATER = FluidTag.gt6Modern("water");
    public static final FluidTag STEAM = FluidTag.gt6Modern("steam");
    public static final FluidTag DISTILLED = FluidTag.gt6Modern("distilled");
    public static final FluidTag MOLTEN = FluidTag.gt6Modern("molten");
    public static final FluidTag METAL = FluidTag.gt6Modern("metal");

    private FluidTags() {
    }
}
