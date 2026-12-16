// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.machine.ToolJuicerBlockEntity;
import org.junit.jupiter.api.Test;

class ToolJuicerModelBindingTest {
    @Test void actualJuicerWorldAndItemUseDedicatedMeshWithoutReplacingOtherMachines() {
        var id = ResourceLocation.parse("gt6modern:machine/tool_machine/32722");
        var world = new ModelResourceLocation(id, "");
        var item = ModelResourceLocation.inventory(id);
        var other = ModelResourceLocation.inventory(ResourceLocation.parse("gt6modern:machine/tool_machine/32703"));
        BakedModel original = new EmptyModel();
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        models.put(world, original); models.put(item, original); models.put(other, original);
        ToolJuicerModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        assertNotSame(original, models.get(world));
        assertNotSame(original, models.get(item));
        assertEquals(38, models.get(item).getQuads(null, null, RandomSource.create(1)).size());
        assertSame(original, models.get(other));
    }

    @Test void actualClientBootstrapReceivesBakingEventAndInstallsJuicerModels() {
        var bus = BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        var id = ResourceLocation.parse("gt6modern:machine/tool_machine/32722");
        var world = new ModelResourceLocation(id, "");
        var item = ModelResourceLocation.inventory(id);
        var other = ModelResourceLocation.inventory(ResourceLocation.parse("gt6modern:machine/tool_machine/32703"));
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        BakedModel original = new EmptyModel();
        models.put(world, original); models.put(item, original); models.put(other, original);
        // This listener consumes only the event's baked map and sprite getter, never a bakery.
        bus.post(new ModelEvent.ModifyBakingResult(models, ignored -> UnitTextureAtlasSprite.INSTANCE, null));
        assertNotSame(original, models.get(world), "Actual client event subscription did not install the world Juicer renderer");
        assertEquals(38, models.get(world).getQuads(null, null, RandomSource.create(1),
            ModelData.EMPTY, RenderType.cutoutMipped()).size());
        assertNotSame(original, models.get(item), "Actual client event subscription did not install the inventory Juicer renderer");
        assertEquals(38, models.get(item).getQuads(null, null, RandomSource.create(1)).size());
        assertSame(original, models.get(other), "Unrelated tool machine model must stay original");
    }

    @Test void placedJuicerUsesCurrentLiquidOnItsOwnRenderLayerAndTheItemStaysEmpty() {
        var id = ResourceLocation.parse("gt6modern:machine/tool_machine/32722");
        var worldKey = new ModelResourceLocation(id, "");
        var itemKey = ModelResourceLocation.inventory(id);
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        models.put(worldKey, new EmptyModel());
        models.put(itemKey, new EmptyModel());

        var first = FluidId.parse("gt6modern:fish_oil");
        var second = FluidId.parse("minecraft:water");
        var missing = FluidId.parse("gt6modern:missing_juice");
        var firstSprite = new TestSprite();
        var secondSprite = new TestSprite();
        ToolJuicerModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE, fluid -> {
            if (fluid.equals(first)) return new ToolJuicerMesh.FluidSurface(firstSprite, 0xffaabbcc);
            if (fluid.equals(missing)) return null;
            assertEquals(second, fluid);
            return new ToolJuicerMesh.FluidSurface(secondSprite, 0x88556677);
        });

        var world = models.get(worldKey);
        var item = models.get(itemKey);
        var random = RandomSource.create(1);
        var empty = display(Optional.empty());
        var filled = display(Optional.of(first));
        var refilled = display(Optional.of(second));
        assertEquals(38, world.getQuads(null, null, random, empty, null).size());
        assertFalse(world.getRenderTypes(null, random, empty).contains(RenderType.translucent()));
        assertTrue(world.getRenderTypes(null, random, filled).contains(RenderType.translucent()));
        assertEquals(38, world.getQuads(null, null, random, filled, RenderType.cutoutMipped()).size());

        var firstLiquid = world.getQuads(null, null, random, filled, RenderType.translucent());
        var secondLiquid = world.getQuads(null, null, random, refilled, RenderType.translucent());
        assertEquals(1, firstLiquid.size());
        assertEquals(1, secondLiquid.size());
        assertLiquid(firstLiquid.getFirst(), firstSprite, 0xffccbbaa);
        assertLiquid(secondLiquid.getFirst(), secondSprite, 0x88776655);
        assertEquals(39, world.getQuads(null, null, random, refilled, null).size());
        assertTrue(world.getQuads(null, Direction.UP, random, refilled, RenderType.translucent()).isEmpty());
        assertTrue(world.getQuads(null, null, random, empty, RenderType.translucent()).isEmpty());
        var unknown = display(Optional.of(missing));
        assertTrue(world.getQuads(null, null, random, unknown, RenderType.translucent()).isEmpty());
        assertEquals(38, world.getQuads(null, null, random, unknown, null).size());
        assertEquals(38, world.getQuads(null, null, random, empty, null).size());

        assertSame(item, item.applyTransform(ItemDisplayContext.GUI, new PoseStack(), false));
        assertEquals(List.of(item), item.getRenderPasses(null, false));
        assertEquals(38, item.getQuads(null, null, random, filled, null).size());
    }

    private static ModelData display(Optional<FluidId> id) {
        return ModelData.builder().with(ToolJuicerBlockEntity.DISPLAY_FLUID, id).build();
    }

    private static void assertLiquid(BakedQuad quad, TextureAtlasSprite sprite, int abgr) {
        assertSame(sprite, quad.getSprite());
        assertEquals(Direction.UP, quad.getDirection());
        var vertices = quad.getVertices();
        int stride = vertices.length / 4;
        for (int v = 0; v < 4; v++) {
            assertEquals(3 / 16F, Float.intBitsToFloat(vertices[v * stride + 1]));
            assertEquals(abgr, vertices[v * stride + IQuadTransformer.COLOR]);
        }
    }

    private static final class TestSprite extends TextureAtlasSprite {
        TestSprite() {
            super(UnitTextureAtlasSprite.LOCATION, UnitTextureAtlasSprite.INSTANCE.contents(), 1, 1, 0, 0);
        }
    }

    private static final class EmptyModel implements BakedModel {
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) { return List.of(); }
        public boolean useAmbientOcclusion() { return true; }
        public boolean isGui3d() { return true; }
        public boolean usesBlockLight() { return true; }
        public boolean isCustomRenderer() { return false; }
        public TextureAtlasSprite getParticleIcon() { return UnitTextureAtlasSprite.INSTANCE; }
        public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
    }
}
