// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashMap;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.control.AdvancedButtonState;
import org.gt6modern.neoforge.data.AdvancedButtonAssets;
import org.junit.jupiter.api.Test;

class AdvancedButtonModelsTest {
    @Test void sourceDesignsAndGlowTruthTable() {
        assertEquals(94, java.util.Arrays.stream(AdvancedButtonModels.FAMILY_COUNTS).sum());
        for (int family = 0; family < 7; family++) for (int index = 0; index < AdvancedButtonModels.FAMILY_COUNTS[family]; index++) {
            for (boolean active : new boolean[]{false,true}) for (boolean inverted : new boolean[]{false,true}) {
                var v = AdvancedButtonModels.visual(new AdvancedButtonState.Snapshot(active, false, inverted, false, 15, 0, 20, family, index));
                assertEquals(family, v.family()); assertEquals(index, v.index()); assertEquals(active != inverted, v.on());
            }
        }
    }
    @Test void sixThinBoundsOutwardWindingAndSeparateFullbrightLayers() {
        for (Direction facing : Direction.values()) for (Direction side : Direction.values()) for (boolean glow : new boolean[]{false,true}) {
            var quad = AdvancedButtonModels.quad(facing, side, 0xffabcdef, glow, UnitTextureAtlasSprite.INSTANCE);
            assertEquals(side, FaceBakery.calculateFacing(quad.getVertices()));
            assertEquals(!glow, quad.isShade());
            int[] vertices = quad.getVertices();
            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * IQuadTransformer.STRIDE;
                assertEquals(glow ? 0x00f000f0 : 0, vertices[offset + IQuadTransformer.UV2]);
                for (int axis = 0; axis < 3; axis++) {
                    float coordinate = Float.intBitsToFloat(vertices[offset + IQuadTransformer.POSITION + axis]);
                    float min = axis == facing.getAxis().ordinal() ? (facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? .875F : 0) : .25F;
                    float max = min + (axis == facing.getAxis().ordinal() ? .125F : .5F);
                    assertTrue(coordinate == min || coordinate == max);
                }
            }
        }
    }
    @Test void sixVariantsAndActualClientBakingEvent() {
        var id = ResourceLocation.parse("gt6modern:machine/placeable/32711");
        assertEquals(6, AdvancedButtonAssets.blockstate(id).getAsJsonObject("variants").size());
        for (Direction facing : Direction.values()) assertEquals(4, AdvancedButtonAssets.model(facing).getAsJsonArray("elements").size());
        var bus = BusBuilder.builder().build(); Gt6Client.bootstrap(bus);
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        var inventory = ModelResourceLocation.inventory(id); var original = new EmptyModel(); models.put(inventory, original);
        bus.post(new ModelEvent.ModifyBakingResult(models, ignored -> UnitTextureAtlasSprite.INSTANCE, null));
        assertNotSame(original, models.get(inventory));
        assertEquals(24, models.get(inventory).getQuads(null, null, RandomSource.create(0)).size());
    }
    @Test void generatedDownUvsMatchLegacyBoundsForEveryFacingAndLayer() {
        for (Direction facing : Direction.values()) {
            var model = AdvancedButtonAssets.model(facing);
            for (var raw : model.getAsJsonArray("elements")) {
                var element = raw.getAsJsonObject();
                var from = element.getAsJsonArray("from"); var to = element.getAsJsonArray("to");
                var uv = element.getAsJsonObject("faces").getAsJsonObject("down").getAsJsonArray("uv");
                assertEquals(List.of(from.get(0).getAsInt(), from.get(2).getAsInt(), to.get(0).getAsInt(), to.get(2).getAsInt()),
                    java.util.stream.StreamSupport.stream(uv.spliterator(), false).map(value -> value.getAsInt()).toList());
            }
        }
        var north = AdvancedButtonAssets.model(Direction.NORTH).getAsJsonArray("elements").get(0).getAsJsonObject();
        var south = AdvancedButtonAssets.model(Direction.SOUTH).getAsJsonArray("elements").get(0).getAsJsonObject();
        assertEquals("[4,14,12,16]", north.getAsJsonObject("faces").getAsJsonObject("down").get("uv").toString());
        assertEquals("[4,0,12,2]", south.getAsJsonObject("faces").getAsJsonObject("down").get("uv").toString());
    }
    @Test void actualFallbackBlockAndItemColorEventsUseTinAlloyWithoutDoubleTint() throws Exception {
        var blockConstructor = net.minecraft.client.color.block.BlockColors.class.getDeclaredConstructor();
        blockConstructor.setAccessible(true); var blockColors = blockConstructor.newInstance();
        var itemConstructor = net.minecraft.client.color.item.ItemColors.class.getDeclaredConstructor();
        itemConstructor.setAccessible(true); var itemColors = itemConstructor.newInstance();
        var bus = BusBuilder.builder().build(); Gt6Client.bootstrap(bus);
        bus.post(new net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block(blockColors));
        bus.post(new net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item(itemColors, blockColors));
        var id = ResourceLocation.parse("gt6modern:machine/placeable/32711");
        var block = (org.gt6modern.neoforge.machine.AdvancedButtonBlock)
            org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(id).get();
        assertEquals("gt6modern:tin_alloy", block.entry().materialId());
        int expected = org.gt6modern.neoforge.data.CompleteMaterialAppearance.require(
            org.gt6modern.core.material.MaterialId.parse(block.entry().materialId())).argb();
        var stack = new net.minecraft.world.item.ItemStack(block);
        assertEquals(expected, blockColors.getColor(block.defaultBlockState(), null, net.minecraft.core.BlockPos.ZERO, 0));
        assertEquals(expected, itemColors.getColor(stack, 0));
        for (int tint : new int[]{-1, 1}) {
            assertEquals(-1, blockColors.getColor(block.defaultBlockState(), null, net.minecraft.core.BlockPos.ZERO, tint));
            assertEquals(-1, itemColors.getColor(stack, tint));
        }
        assertEquals(-1, AdvancedButtonModels.quad(Direction.NORTH, Direction.DOWN, expected, false,
            UnitTextureAtlasSprite.INSTANCE).getTintIndex());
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
