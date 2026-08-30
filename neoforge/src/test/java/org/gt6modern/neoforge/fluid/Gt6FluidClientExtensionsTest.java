// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidType;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.junit.jupiter.api.Test;

/**
 * T127H-FLUID-ASSETS-B (issue #38): every GT6-owned FluidType must report
 * non-null still/flowing sprites and a catalog-derived tint through
 * {@link FluidType#initializeClient}, because
 * {@code FluidSpriteCache.getFluidSprites} uses the returned locations as
 * immutable-map keys: a null sprite from the
 * {@link IClientFluidTypeExtensions} defaults is exactly the reported
 * render NPE (LiquidBlockRenderer/REI/JEI).
 */
class Gt6FluidClientExtensionsTest {
    private static final byte[] PNG_MAGIC = {
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    @Test
    void everyCatalogFluidHasStillFlowingAndTint() {
        CompleteFluidCatalog catalog = Gt6Fluids.catalog();
        // Issue #38 impact surface: the complete GT6-owned fluid catalog.
        // The issue's headline number 833 counts every data row of the
        // generated TSV (834 lines - 1 header); the actual FluidType
        // surface is the 681 "fluid" rows - the other 152 rows are fixed
        // fluid containers (bucket-like items), which have no FluidType.
        assertEquals(681, catalog.entries().size());
        for (FluidCatalogEntry entry : catalog.entries()) {
            FluidType type = Gt6Fluids.source(entry.id()).get().getFluidType();
            assertNotNull(type, entry.id()::toString);

            List<IClientFluidTypeExtensions> collected = new ArrayList<>();
            Consumer<IClientFluidTypeExtensions> consumer = collected::add;
            type.initializeClient(consumer);
            // Exactly one extension must be registered; zero extensions or
            // null textures reproduce the issue #38 NPE path.
            assertEquals(1, collected.size(), entry.id()::toString);
            IClientFluidTypeExtensions extensions = collected.get(0);
            assertEquals(
                Gt6Fluids.STILL_TEXTURE,
                extensions.getStillTexture(),
                entry.id() + " still texture"
            );
            assertEquals(
                Gt6Fluids.FLOWING_TEXTURE,
                extensions.getFlowingTexture(),
                entry.id() + " flowing texture"
            );
            assertEquals(
                0xFF00_0000
                    | (entry.definition().color().red() << 16)
                    | (entry.definition().color().green() << 8)
                    | entry.definition().color().blue(),
                extensions.getTintColor(),
                entry.id() + " tint"
            );
        }
    }

    @Test
    void sharedTintableSpritesExistAndAreDeterministicPngs() throws IOException, java.security.NoSuchAlgorithmException {
        for (String texture : new String[] {"still", "flowing"}) {
            String path = "/assets/gt6modern/textures/block/fluid/" + texture + ".png";
            byte[] bytes;
            try (InputStream input = getClass().getResourceAsStream(path)) {
                assertNotNull(input, "Missing fluid sprite: " + path);
                bytes = input.readAllBytes();
            }
            assertArrayEquals(PNG_MAGIC, java.util.Arrays.copyOf(bytes, 8), path);
            // Deterministic 16x16 opaque white placeholder (zlib level 9),
            // identical for both sprites and tinted per fluid at render time.
            String sha256 = hex(MessageDigest.getInstance("SHA-256").digest(bytes));
            assertEquals(
                "84fa319f11ad9113f7bc2b1c76a14b62763893bead1b877bb1adf5c16c44e592",
                sha256,
                path
            );
            assertEquals(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "block/fluid/" + texture),
                "still".equals(texture) ? Gt6Fluids.STILL_TEXTURE : Gt6Fluids.FLOWING_TEXTURE
            );
        }
    }

    private static String hex(byte[] digest) {
        StringBuilder builder = new StringBuilder();
        for (byte value : digest) {
            builder.append(String.format("%02x", value));
        }
        return builder.toString();
    }
}
