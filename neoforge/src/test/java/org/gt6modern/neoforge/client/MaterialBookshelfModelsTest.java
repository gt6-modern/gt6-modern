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
import org.gt6modern.core.machine.MaterialStorageVariant;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MaterialBookshelfModelsTest {
    @Test void actualClientEventWrapsOnlyGlowingShelvesInAllWorldAndItemLocations() {
        var models = models(); var originals = new HashMap<>(models);
        var bus = BusBuilder.builder().build(); Gt6Client.bootstrap(bus);
        bus.post(new ModelEvent.ModifyBakingResult(models, ignored -> UnitTextureAtlasSprite.INSTANCE, null));
        for (var variant : MaterialStorageVariant.all()) {
            var id = ResourceLocation.parse(variant.entry().id().toString());
            var block = Gt6Blocks.machineBlocks().get(id).get();
            boolean glowing = variant.bookshelf() && variant.glowing();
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
    @Test void reloadOwnsFreshModelsAndDoesNotMutateOriginalOrDynamicContentQuads() {
        var first = models(); var second = models();
        MaterialBookshelfModels.install(first, ignored -> UnitTextureAtlasSprite.INSTANCE);
        MaterialBookshelfModels.install(second, ignored -> UnitTextureAtlasSprite.INSTANCE);
        var key = ModelResourceLocation.inventory(ResourceLocation.parse("gt6modern:machine/storage_item/7154"));
        var a = first.get(key).getQuads(null, null, RandomSource.create(0)).getFirst();
        var b = second.get(key).getQuads(null, null, RandomSource.create(0)).getFirst();
        assertNotSame(a, b);
        assertSame(a, first.get(key).getQuads(null, null, RandomSource.create(0)).getFirst());
        var dynamicContents = new OriginalModel().quads.getFirst();
        for (int v = 0; v < 4; v++) assertEquals(0, dynamicContents.getVertices()[v * IQuadTransformer.STRIDE + IQuadTransformer.UV2]);
    }
    private static void assertQuads(BakedModel original, BakedModel model, BlockState state, Direction side, boolean glowing) {
        var before = original.getQuads(state, side, RandomSource.create(0)).getFirst();
        for (var actual : List.of(model.getQuads(state, side, RandomSource.create(0)),
                model.getQuads(state, side, RandomSource.create(0), ModelData.EMPTY, null))) {
            var quad = actual.getFirst();
            assertSame(before.getSprite(), quad.getSprite()); assertEquals(before.getTintIndex(), quad.getTintIndex());
            assertEquals(before.getDirection(), quad.getDirection());
            if (!glowing) assertSame(before, quad);
            else { assertFalse(quad.isShade()); assertFalse(quad.hasAmbientOcclusion()); }
            for (int v = 0; v < 4; v++) {
                int offset = v * IQuadTransformer.STRIDE;
                assertEquals(glowing ? 0x00f000f0 : 0, quad.getVertices()[offset + IQuadTransformer.UV2]);
                assertEquals(0, before.getVertices()[offset + IQuadTransformer.UV2]);
                for (int attribute : new int[]{IQuadTransformer.POSITION, IQuadTransformer.POSITION + 1, IQuadTransformer.POSITION + 2,
                        IQuadTransformer.COLOR, IQuadTransformer.UV0, IQuadTransformer.UV0 + 1, IQuadTransformer.NORMAL}) {
                    assertEquals(before.getVertices()[offset + attribute], quad.getVertices()[offset + attribute]);
                }
            }
        }
    }
    private static Map<ModelResourceLocation, BakedModel> models() {
        Map<ModelResourceLocation, BakedModel> result = new HashMap<>();
        for (var variant : MaterialStorageVariant.all()) {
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
            var builder = new QuadBakingVertexConsumer(); builder.setSprite(UnitTextureAtlasSprite.INSTANCE);
            builder.setDirection(Direction.NORTH); builder.setTintIndex(0); builder.setShade(true); builder.setHasAmbientOcclusion(true);
            for (int i = 0; i < 4; i++) builder.addVertex(i / 4F, i / 5F, 0.25F).setColor(11, 37, 219, 241)
                .setUv(i / 4F, i / 5F).setLight(0).setNormal(0, 0, -1);
            quads = List.of(builder.bakeQuad());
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
