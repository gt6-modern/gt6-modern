// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidType;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.material.RgbaColor;
import org.junit.jupiter.api.Test;

/**
 * Regression lock for issue #38: every GT6-owned FluidType must install
 * client extensions whose still/flowing sprites are non-null (the
 * NeoForge 21.1.230 defaults return null and NPE inside FluidSpriteCache)
 * and whose tint reproduces the catalog color RGB.
 */
class FluidTypeClientExtensionTest {
    @Test
    void everyCatalogFluidTypeInstallsNonNullStillAndFlowingSprites() {
        int count = 0;
        for (FluidCatalogEntry entry : Gt6Fluids.catalog().entries()) {
            FluidType type = Gt6Fluids.createFluidType(entry);
            List<IClientFluidTypeExtensions> installed = new ArrayList<>();
            type.initializeClient(installed::add);
            assertEquals(1, installed.size(), "exactly one extension for " + entry.id());
            IClientFluidTypeExtensions extensions = installed.get(0);
            assertNotNull(extensions.getStillTexture(), "still sprite for " + entry.id());
            assertNotNull(extensions.getFlowingTexture(), "flowing sprite for " + entry.id());
            assertEquals(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "fluid/still"),
                extensions.getStillTexture(),
                "still sprite id for " + entry.id());
            assertEquals(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "fluid/flowing"),
                extensions.getFlowingTexture(),
                "flowing sprite id for " + entry.id());
            count++;
        }
        // The issue headline says 833, but that counts every fluid-catalog.tsv
        // data row (681 fluids + 152 container rows); one FluidType exists per
        // fluid entry. Lock the actual complete-fluid count.
        assertEquals(681, count, "complete fluid catalog is covered");
    }

    @Test
    void tintReproducesTheCatalogColorRgb() {
        for (FluidCatalogEntry entry : Gt6Fluids.catalog().entries()) {
            FluidType type = Gt6Fluids.createFluidType(entry);
            List<IClientFluidTypeExtensions> installed = new ArrayList<>();
            type.initializeClient(installed::add);
            RgbaColor color = entry.definition().color();
            int expected = 0xFF000000 | (color.red() << 16) | (color.green() << 8) | color.blue();
            assertEquals(expected, installed.get(0).getTintColor(), "tint for " + entry.id());
        }
    }
}
