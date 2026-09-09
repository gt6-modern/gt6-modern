// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class MaterialSurfaceContractTest {
    @Test void stoneSmoothUsesItsSpecificTopSurface() {
        var surface = CompleteMaterialAppearance.smooth(MaterialId.gt6Modern("stone"));
        assertEquals("minecraft:block/smooth_stone", surface.baseTexture());
        assertEquals(0xffffffff, surface.argb());
    }

    @Test void asphaltCopiedSurfaceUsesTheSourceBlockDye() {
        var surface = CompleteMaterialAppearance.smooth(MaterialId.gt6Modern("asphalt"));
        assertEquals("gt6modern:block/legacy/standalone/iconsets/asphalt", surface.baseTexture());
        assertEquals(0xff202020, surface.argb());
        assertFalse(surface.emissive());
    }

    @Test void moltenSteelUsesTheSourceLiquidColor() {
        var surface = CompleteMaterialAppearance.molten(MaterialId.gt6Modern("steel"));
        assertEquals(0xffff140a, surface.argb());
        assertEquals("gt6modern:block/material_family/metallic/molten", surface.baseTexture());
        assertTrue(surface.emissive());
    }

    @Test void moltenCopperInheritsFactoryColorButUsesAnimatedMoltenSurface() {
        var surface = CompleteMaterialAppearance.molten(MaterialId.gt6Modern("copper"));
        assertEquals(0xffff825a, surface.argb());
        assertEquals("gt6modern:block/material_family/copper/molten", surface.baseTexture());
        assertEquals("gt6modern:block/material_family/copper/molten_overlay", surface.overlayTexture().orElseThrow());
        assertTrue(surface.emissive());
    }

    @Test void ironSmoothCopiesTheUntintedVanillaBlock() {
        var surface = CompleteMaterialAppearance.smooth(MaterialId.gt6Modern("iron"));
        assertEquals("minecraft:block/iron_block", surface.baseTexture());
        assertEquals(0xffffffff, surface.argb());
        assertTrue(surface.overlayTexture().isEmpty());
        assertFalse(surface.emissive());
    }

    @Test void quartzSmoothPreservesDifferentSourceFaces() {
        var surface = CompleteMaterialAppearance.smooth(MaterialId.gt6Modern("nether_quartz"));
        assertEquals("minecraft:block/quartz_block_top", surface.texture(CompleteMaterialAppearance.Face.UP));
        assertEquals("minecraft:block/quartz_block_bottom", surface.texture(CompleteMaterialAppearance.Face.DOWN));
        assertEquals("minecraft:block/quartz_block_side", surface.texture(CompleteMaterialAppearance.Face.NORTH));
    }

    @Test void waterMoltenOverrideIsNotGenericEmissiveMetal() {
        var surface = CompleteMaterialAppearance.molten(MaterialId.gt6Modern("water"));
        assertEquals("minecraft:block/water_still", surface.baseTexture());
        assertFalse(surface.emissive());
        assertTrue(surface.overlayTexture().isEmpty());
    }

    @Test void copiedLavaAndGlowstoneRetainTheirOwnBrightness() {
        var lava = CompleteMaterialAppearance.molten(MaterialId.gt6Modern("lava"));
        var glowstone = CompleteMaterialAppearance.molten(MaterialId.gt6Modern("glowstone"));
        assertEquals("minecraft:block/lava_still", lava.baseTexture());
        assertEquals("minecraft:block/glowstone", glowstone.baseTexture());
        assertTrue(lava.emissive());
        assertTrue(glowstone.emissive());
        assertEquals(0xffffffff, lava.argb());
        assertEquals(0xffffffff, glowstone.argb());
    }
}
