// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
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
                ResourceLocation.fromNamespaceAndPath("gt6modern", "block/fluid/still"),
                extensions.getStillTexture(),
                "still sprite id (block-atlas path) for " + entry.id());
            assertEquals(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "block/fluid/flowing"),
                extensions.getFlowingTexture(),
                "flowing sprite id (block-atlas path) for " + entry.id());
            count++;
        }
        // The issue headline says 833, but that counts every fluid-catalog.tsv
        // data row (681 fluids + 152 container rows); one FluidType exists per
        // fluid entry. Lock the actual complete-fluid count.
        assertEquals(681, count, "complete fluid catalog is covered");
    }

    @Test
    void sharedSpriteFilesExistInTheBlockAtlasDirectory() throws IOException {
        // The sprite ids resolve against the block atlas, so the PNGs must
        // live under textures/block/fluid/ (vanilla water_still precedent);
        // a textures/fluid/ path would stay unstitched and render missing.
        for (String name : List.of("still", "flowing")) {
            InputStream stream = FluidTypeClientExtensionTest.class.getResourceAsStream(
                "/assets/gt6modern/textures/block/fluid/" + name + ".png");
            assertNotNull(stream, "missing sprite file textures/block/fluid/" + name + ".png");
            byte[] header = stream.readAllBytes();
            stream.close();
            assertEquals((byte) 0x89, header[0], "PNG magic 0 for " + name);
            assertEquals((byte) 'P', header[1], "PNG magic 1 for " + name);
            assertEquals((byte) 'N', header[2], "PNG magic 2 for " + name);
            assertEquals((byte) 'G', header[3], "PNG magic 3 for " + name);
            assertEquals(16, ((header[16] & 0xFF) << 24) | ((header[17] & 0xFF) << 16)
                | ((header[18] & 0xFF) << 8) | (header[19] & 0xFF), "16px width for " + name);
            assertEquals(16, ((header[20] & 0xFF) << 24) | ((header[21] & 0xFF) << 16)
                | ((header[22] & 0xFF) << 8) | (header[23] & 0xFF), "16px height for " + name);
            assertTrue(
                FluidTypeClientExtensionTest.class.getResource(
                    "/assets/gt6modern/textures/fluid/" + name + ".png") == null,
                "stale non-atlas sprite path must not exist: " + name
            );
        }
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
