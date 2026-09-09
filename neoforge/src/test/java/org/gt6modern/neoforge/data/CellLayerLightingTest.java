// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.client.CellFluidMesh;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class CellLayerLightingTest {
    @Test void glowingMaterialDoesNotMakeSourceUncoloredOverlaysEmissive() {
        var stack = new ItemStack(Gt6Items.catalogMachineBlockItems().get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/32631")).get());
        var overlays = CellFluidMesh.inventory(stack, ignored -> UnitTextureAtlasSprite.INSTANCE)
            .stream().filter(quad -> quad.getTintIndex() == -1).toList();
        assertFalse(overlays.isEmpty());
        for (var quad : overlays) {
            // Cell41-43 applies GLOWING only to colored textures, never overlay constructors.
            assertTrue(quad.isShade(), "Uncolored overlay retains ordinary lighting");
            assertEquals(0, quad.getVertices()[IQuadTransformer.UV2]);
        }
    }

    @Test void fluidLuminosityRemainsItsMinimumBlockLightInsteadOfFullSkyEmission() {
        var fluid = new FluidStack(Gt6Fluids.MOLTEN_COPPER.get(), 1000);
        assertEquals(10, fluid.getFluidType().getLightLevel(fluid));
        var quads = CellFluidMesh.bake(MaterialId.gt6Modern("stainless_steel"), fluid,
            ignored -> UnitTextureAtlasSprite.INSTANCE, actual -> {
                var registered = new java.util.ArrayList<net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions>();
                actual.getFluidType().initializeClient(registered::add);
                return registered.getFirst();
            }).stream().filter(quad -> quad.getTintIndex() == 1).toList();
        assertEquals(12, quads.size());
        // BlockTextureFluid76: luminosity*16 is a minimum, not GLOWING/full skylight.
        for (var quad : quads) for (int vertex = 0; vertex < 4; vertex++) {
            assertEquals(10 * 16, quad.getVertices()[vertex * IQuadTransformer.STRIDE + IQuadTransformer.UV2]);
        }
    }
}
