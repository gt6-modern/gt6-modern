// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.client.CellFluidMesh;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class CellFluidMeshTest {
    // Catches a fixed iron cube/color instead of actual source material layers.
    @Test void actualCellMaterialColorsItsBakedVerticesAndKeepsUncoloredOverlays() {
        var steel = mesh(cell(32611));
        assertFalse(steel.isEmpty(), "Cell must produce actual layered baked geometry");
        // MT.java1759 StainlessSteel RGB200/200/220; baked vertex packing is ABGR.
        assertEquals(0xffdcc8c8, colored(steel, 0).getFirst().getVertices()[IQuadTransformer.COLOR]);
        assertEquals(-1, colored(steel, -1).getFirst().getVertices()[IQuadTransformer.COLOR]);
        var wax = mesh(cell(32600));
        assertNotEquals(colored(steel, 0).getFirst().getVertices()[IQuadTransformer.COLOR],
            colored(wax, 0).getFirst().getVertices()[IQuadTransformer.COLOR]);
    }

    // Catches stale/absent fluid layers when the real stack is filled, drained or refilled.
    @Test void actualFluidChangesVisibleLayersWithoutInventingAmountBasedGeometry() {
        var cell = cell(32611);
        var tank = FluidUtil.getFluidHandler(cell).orElseThrow();
        assertTrue(colored(mesh(cell), 1).isEmpty());
        assertEquals(1000, tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE));
        var water = colored(mesh(cell), 1);
        assertEquals(12, water.size(), "Three source boxes each show fluid on four horizontal faces");
        tank.drain(999, IFluidHandler.FluidAction.EXECUTE);
        var oneMb = colored(mesh(cell), 1);
        assertEquals(water.size(), oneMb.size());
        for (int face = 0; face < water.size(); face++) assertArrayEquals(water.get(face).getVertices(), oneMb.get(face).getVertices());
        tank.drain(1, IFluidHandler.FluidAction.EXECUTE);
        assertTrue(colored(mesh(cell), 1).isEmpty());
        assertEquals(1000, tank.fill(new FluidStack(Gt6Fluids.MOLTEN_COPPER.get(), 1000), IFluidHandler.FluidAction.EXECUTE));
        var copper = colored(mesh(cell), 1);
        assertEquals(12, copper.size());
        assertNotEquals(water.getFirst().getVertices()[IQuadTransformer.COLOR],
            copper.getFirst().getVertices()[IQuadTransformer.COLOR]);
    }
    // MT factory varargs mark these three actual Cell materials GLOWING, not base Draconium.
    @Test void glowingMaterialLayersCarryFullBrightnessWithoutMakingOrdinaryDraconiumGlow() {
        for (int id : new int[]{32630, 32623, 32631}) {
            var material = colored(mesh(cell(id)), 0);
            assertFalse(material.isEmpty(), "Glowing Cell must have actual material quads");
            for (var quad : material) {
                assertFalse(quad.isShade());
                for (int vertex = 0; vertex < 4; vertex++) {
                    assertEquals(0x00f000f0, quad.getVertices()[vertex * IQuadTransformer.STRIDE + IQuadTransformer.UV2]);
                }
            }
        }
        var ordinary = colored(mesh(cell(32622)), 0);
        assertFalse(ordinary.isEmpty());
        assertTrue(ordinary.getFirst().isShade());
        assertNotEquals(0x00f000f0, ordinary.getFirst().getVertices()[IQuadTransformer.UV2]);
    }
    private static List<BakedQuad> colored(List<BakedQuad> quads, int tint) {
        return quads.stream().filter(quad -> quad.getTintIndex() == tint).toList();
    }
    private static List<BakedQuad> mesh(ItemStack stack) {
        installActualFluidClientExtensions();
        return CellFluidMesh.inventory(stack, ignored -> UnitTextureAtlasSprite.INSTANCE);
    }
    private static void installActualFluidClientExtensions() {
        net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event;
        try {
            var constructor = net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            event = constructor.newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Actual client extension event fixture could not be constructed", exception);
        }
        if (net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(Fluids.WATER)
                == net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.DEFAULT) {
            try {
                // Vanilla fluid appearances are registered by this real client event, not FluidType.initializeClient.
                var registration = net.neoforged.neoforge.client.ClientNeoForgeMod.class.getDeclaredMethod(
                    "onRegisterClientExtensions", event.getClass());
                registration.setAccessible(true);
                registration.invoke(null, event);
            } catch (ReflectiveOperationException exception) {
                throw new AssertionError("Actual NeoForge client appearance registration failed", exception);
            }
        }
        var copper = Gt6Fluids.MOLTEN_COPPER.get().getFluidType();
        if (net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(copper)
                == net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.DEFAULT) {
            copper.initializeClient(extension -> event.registerFluidType(extension, copper));
        }
    }
    private static ItemStack cell(int id) {
        return new ItemStack(Gt6Items.catalogMachineBlockItems().get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get());
    }
}
