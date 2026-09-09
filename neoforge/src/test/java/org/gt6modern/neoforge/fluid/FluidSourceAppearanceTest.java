// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

/** Source-derived rendering behavior from pinned FL.java lines 1071-1102. */
class FluidSourceAppearanceTest {
    @Test
    void moltenMaterialFluidUsesItsLiquidFamilyAndColor() {
        assertAppearance(
            "molten_copper",
            "block/material_family/copper/molten",
            0xFFFF825A
        );
    }

    @Test
    void materialGasUsesItsGasFamilyAndOpaqueRgbTint() {
        assertAppearance(
            "oxygen",
            "block/material_family/dull/gas",
            0xFF0064C8
        );
    }

    @Test
    void nullExplicitRgbaMeansUncoloured() {
        assertAppearance("dragonbreath", "block/fluid/source/dragonbreath", 0xFFFFFFFF);
    }

    @Test
    void explicitDyeLoopUsesItsSharedIconAndDyeColor() {
        assertAppearance("dye_watermixed_black", "block/fluid/source/dyes.water", 0xFF202020);
    }

    private static void assertAppearance(String path, String texturePath, int argb) {
        FluidCatalogEntry entry = Gt6Fluids.catalog().get(FluidId.gt6Modern(path)).orElseThrow();
        List<IClientFluidTypeExtensions> installed = new ArrayList<>();
        Gt6Fluids.createFluidType(entry).initializeClient(installed::add);
        assertEquals(1, installed.size(), "one client extension for " + path);

        IClientFluidTypeExtensions extension = installed.getFirst();
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("gt6modern", texturePath);
        assertEquals(texture, extension.getStillTexture(), "source still sprite for " + path);
        assertEquals(texture, extension.getFlowingTexture(), "source flowing sprite for " + path);
        assertEquals(argb, extension.getTintColor(), "source tint for " + path);
    }
}
