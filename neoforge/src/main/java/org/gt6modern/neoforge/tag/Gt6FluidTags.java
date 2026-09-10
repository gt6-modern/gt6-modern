// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.tag;


import org.gt6modern.core.Gt6ModernCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;

import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

/** Stable data-pack tag identities for the current GT6 Modern fluid batch. */
public final class Gt6FluidTags {
    public static final TagKey<Fluid> ALL = local("catalog/all");
    public static final TagKey<Fluid> LIQUID = local("catalog/liquid");
    public static final TagKey<Fluid> GAS = local("catalog/gas");
    public static final TagKey<Fluid> PLASMA = local("catalog/plasma");
    public static final TagKey<Fluid> STEAM = local("steam");
    public static final TagKey<Fluid> DISTILLED_WATER = local("distilled_water");
    public static final TagKey<Fluid> MOLTEN_METAL = local("molten_metal");
    public static final TagKey<Fluid> COMMON_MOLTEN_COPPER = common("molten_copper");
    public static final TagKey<Fluid> COMMON_MOLTEN_TIN = common("molten_tin");
    public static final TagKey<Fluid> COMMON_MOLTEN_BRONZE = common("molten_bronze");

    private Gt6FluidTags() {
    }

    private static TagKey<Fluid> local(String path) {
        return tag(ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, path));
    }

    private static TagKey<Fluid> common(String path) {
        return tag(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static TagKey<Fluid> tag(ResourceLocation id) {
        return TagKey.create(Registries.FLUID, id);
    }
}