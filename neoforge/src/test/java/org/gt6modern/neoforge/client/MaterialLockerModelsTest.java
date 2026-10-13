// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MaterialLockerModelsTest {
    @Test void actualClientEventWrapsOnlyGlowingLockerColoredLayersInAllWorldAndItemLocations() {
        var models = models(); var originals = new HashMap<>(models);
        var bus = BusBuilder.builder().build(); Gt6Client.bootstrap(bus);
        bus.post(new ModelEvent.ModifyBakingResult(models, ignored -> UnitTextureAtlasSprite.INSTANCE, null));
        for (var variant : MaterialChestLockerVariant.all()) {
            var id = ResourceLocation.parse(variant.entry().id().toString());
            var block = Gt6Blocks.machineBlocks().get(id).get();
            boolean glowing = variant.locker() && variant.glowing();
            for (var state : block.getStateDefinition().getPossibleStates()) {
                var key = BlockModelShaper.stateToModelLocation(state);
                var model = models.get(key); var original = originals.get(key);
                if (glowing) assertNotSame(original, model); else assertSame(original, model);
                for (Direction side : Direction.values()) assertQuads(original, model, state, side, glowing);
                assertQuads(original, model, state, null, glowing);
            }
            var key = ModelResourceLocation.inventory(id); var item = block.asItem().getDefaultInstance();
            var model = models.get(key); var original = originals.get(key);
            if (glowing) {
                assertNotSame(original, model);
                for (var context : ItemDisplayContext.values()) {
                    assertSame(model, model.applyTransform(context, new PoseStack(), false));
                    assertSame(model, model.applyTransform(context, new PoseStack(), true));
                }
                assertEquals(List.of(model), model.getRenderPasses(item, false));
                assertEquals(List.of(model), model.getRenderPasses(item, true));
            } else assertSame(original, model);
            assertQuads(original, model, null, null, glowing);
        }
        assertEquals(originals.keySet(), models.keySet());
    }
    @Test void reloadOwnsFreshModelsAndDoesNotMutateOriginalOrOverlayQuads() {
        var first = models(); var second = models();
        MaterialLockerModels.install(first, ignored -> UnitTextureAtlasSprite.INSTANCE);
        MaterialLockerModels.install(second, ignored -> UnitTextureAtlasSprite.INSTANCE);
        var key = ModelResourceLocation.inventory(ResourceLocation.parse("gt6modern:machine/storage_item/7354"));
        var a = first.get(key).getQuads(null, null, RandomSource.create(0)).getFirst();
        var b = second.get(key).getQuads(null, null, RandomSource.create(0)).getFirst();
        assertNotSame(a, b);
        assertSame(a, first.get(key).getQuads(null, null, RandomSource.create(0)).getFirst());
        var dynamicContents = new OriginalModel().quads.get(1);
        for (int v = 0; v < 4; v++) assertEquals(0, dynamicContents.getVertices()[v * IQuadTransformer.STRIDE + IQuadTransformer.UV2]);
    }
    private static void assertQuads(BakedModel original, BakedModel model, BlockState state, Direction side, boolean glowing) {
        var before = original.getQuads(state, side, RandomSource.create(0));
        assertTrue(model.useAmbientOcclusion(), "untinted overlays keep their original ambient lighting");
        for (var actual : List.of(model.getQuads(state, side, RandomSource.create(0)),
                model.getQuads(state, side, RandomSource.create(0), ModelData.EMPTY, null))) {
            assertEquals(2, actual.size());
            assertSame(before.get(1), actual.get(1), "overlay must remain the original ambient-lit quad");
            for (int index = 0; index < actual.size(); index++) {
                var source = before.get(index); var quad = actual.get(index); boolean lit = glowing && index == 0;
                assertSame(source.getSprite(), quad.getSprite()); assertEquals(source.getTintIndex(), quad.getTintIndex());
                assertEquals(source.getDirection(), quad.getDirection());
                if (!lit) assertSame(source, quad);
                else { assertFalse(quad.isShade()); assertFalse(quad.hasAmbientOcclusion()); }
                for (int v = 0; v < 4; v++) {
                    int offset = v * IQuadTransformer.STRIDE;
                    assertEquals(lit ? 0x00f000f0 : 0, quad.getVertices()[offset + IQuadTransformer.UV2]);
                    assertEquals(0, source.getVertices()[offset + IQuadTransformer.UV2]);
                    for (int attribute : new int[]{IQuadTransformer.POSITION, IQuadTransformer.POSITION + 1, IQuadTransformer.POSITION + 2,
                            IQuadTransformer.COLOR, IQuadTransformer.UV0, IQuadTransformer.UV0 + 1, IQuadTransformer.NORMAL}) {
                        assertEquals(source.getVertices()[offset + attribute], quad.getVertices()[offset + attribute]);
                    }
                }
            }
        }
    }

    @Test void registeredBlockAndItemColorsCoverAll120AndOnlyTintZero() throws Exception {
        var blocks = construct(net.minecraft.client.color.block.BlockColors.class);
        var items = construct(net.minecraft.client.color.item.ItemColors.class);
        var bus = BusBuilder.builder().build(); Gt6Client.bootstrap(bus);
        bus.post(new net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block(blocks));
        bus.post(new net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item(items, blocks));
        for (var variant : MaterialChestLockerVariant.all()) {
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(variant.entry().id().toString())).get();
            int color = org.gt6modern.neoforge.data.CompleteMaterialAppearance.require(variant.materialId()).argb();
            for (var state : block.getStateDefinition().getPossibleStates()) {
                assertEquals(color, blocks.getColor(state, null, net.minecraft.core.BlockPos.ZERO, 0));
                assertEquals(-1, blocks.getColor(state, null, net.minecraft.core.BlockPos.ZERO, -1));
                assertEquals(-1, blocks.getColor(state, null, net.minecraft.core.BlockPos.ZERO, 1));
            }
            assertEquals(color, items.getColor(block.asItem().getDefaultInstance(), 0));
            assertEquals(-1, items.getColor(block.asItem().getDefaultInstance(), -1));
            assertEquals(-1, items.getColor(block.asItem().getDefaultInstance(), 1));
        }
    }
    private static <T> T construct(Class<T> type) throws Exception {
        var constructor = type.getDeclaredConstructor(); constructor.setAccessible(true); return constructor.newInstance();
    }
    private static Map<ModelResourceLocation, BakedModel> models() {
        Map<ModelResourceLocation, BakedModel> result = new HashMap<>();
        for (var variant : MaterialChestLockerVariant.all()) {
            var id = ResourceLocation.parse(variant.entry().id().toString());
            for (var state : Gt6Blocks.machineBlocks().get(id).get().getStateDefinition().getPossibleStates()) {
                result.put(BlockModelShaper.stateToModelLocation(state), new OriginalModel());
            }
            result.put(ModelResourceLocation.inventory(id), new OriginalModel());
        }
        return result;
    }
    private static final class OriginalModel implements BakedModel {
        final List<BakedQuad> quads;
        OriginalModel() {
            var layers = new java.util.ArrayList<BakedQuad>();
            for (int tint : new int[]{0, -1}) {
                var builder = new QuadBakingVertexConsumer(); builder.setSprite(UnitTextureAtlasSprite.INSTANCE);
                builder.setDirection(Direction.NORTH); builder.setTintIndex(tint); builder.setShade(true); builder.setHasAmbientOcclusion(true);
                for (int i = 0; i < 4; i++) builder.addVertex(i / 4F, i / 5F, 0.25F).setColor(11, 37, 219, 241)
                    .setUv(i / 4F, i / 5F).setLight(0).setNormal(0, 0, -1);
                layers.add(builder.bakeQuad());
            }
            quads = List.copyOf(layers);
        }
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) { return quads; }
        @Override public boolean useAmbientOcclusion() { return true; }
        @Override public boolean isGui3d() { return true; }
        @Override public boolean usesBlockLight() { return true; }
        @Override public boolean isCustomRenderer() { return false; }
        @Override public TextureAtlasSprite getParticleIcon() { return UnitTextureAtlasSprite.INSTANCE; }
        @Override public ItemTransforms getTransforms() { return ItemTransforms.NO_TRANSFORMS; }
        @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
        @Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) { return List.of(); }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
    }
}
