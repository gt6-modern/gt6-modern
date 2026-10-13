// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.gt6modern.core.machine.MaterialStorageVariant;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Reload-owned fullbright frame wrappers. Dynamic books/bottles and world light are untouched. */
public final class MaterialBookshelfModels {
    private MaterialBookshelfModels() { }
    public static void install(Map<ModelResourceLocation, BakedModel> models,
            Function<Material, TextureAtlasSprite> sprites) {
        for (var variant : MaterialStorageVariant.all()) {
            if (!variant.bookshelf() || !variant.glowing()) continue;
            var id = ResourceLocation.parse(variant.entry().id().toString());
            var holder = Gt6Blocks.machineBlocks().get(id);
            if (holder == null) continue;
            for (var state : holder.get().getStateDefinition().getPossibleStates()) {
                models.computeIfPresent(BlockModelShaper.stateToModelLocation(state), (key, original) -> new FrameModel(original));
            }
            models.computeIfPresent(ModelResourceLocation.inventory(id), (key, original) -> new FrameModel(original));
        }
    }

    private static final class FrameModel extends BakedModelWrapper<BakedModel> {
        private final Map<BakedQuad, BakedQuad> frames = new ConcurrentHashMap<>();
        FrameModel(BakedModel original) { super(original); }
        private List<BakedQuad> fullbright(List<BakedQuad> quads) {
            return quads.stream().map(quad -> frames.computeIfAbsent(quad, MaterialBookshelfModels::fullbright)).toList();
        }
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            return fullbright(originalModel.getQuads(state, side, random));
        }
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
                ModelData data, RenderType type) {
            return fullbright(originalModel.getQuads(state, side, random, data, type));
        }
        @Override public boolean useAmbientOcclusion() { return false; }
        @Override public net.neoforged.neoforge.common.util.TriState useAmbientOcclusion(
                BlockState state, ModelData data, RenderType type) {
            return net.neoforged.neoforge.common.util.TriState.FALSE;
        }
        @Override public BakedModel applyTransform(net.minecraft.world.item.ItemDisplayContext context,
                com.mojang.blaze3d.vertex.PoseStack poses, boolean leftHand) {
            getTransforms().getTransform(context).apply(leftHand, poses);
            return this;
        }
        @Override public List<BakedModel> getRenderPasses(net.minecraft.world.item.ItemStack stack, boolean fabulous) {
            return List.of(this);
        }
    }

    private static BakedQuad fullbright(BakedQuad source) {
        var builder = new QuadBakingVertexConsumer();
        builder.setDirection(source.getDirection()); builder.setSprite(source.getSprite());
        builder.setTintIndex(source.getTintIndex()); builder.setShade(false); builder.setHasAmbientOcclusion(false);
        int[] vertices = source.getVertices();
        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * IQuadTransformer.STRIDE;
            int color = vertices[offset + IQuadTransformer.COLOR];
            builder.addVertex(Float.intBitsToFloat(vertices[offset + IQuadTransformer.POSITION]),
                    Float.intBitsToFloat(vertices[offset + IQuadTransformer.POSITION + 1]),
                    Float.intBitsToFloat(vertices[offset + IQuadTransformer.POSITION + 2]))
                .setColor(color & 255, (color >>> 8) & 255, (color >>> 16) & 255, color >>> 24)
                .setUv(Float.intBitsToFloat(vertices[offset + IQuadTransformer.UV0]),
                    Float.intBitsToFloat(vertices[offset + IQuadTransformer.UV0 + 1]))
                .setLight(0x00f000f0)
                .setNormal(source.getDirection().getStepX(), source.getDirection().getStepY(), source.getDirection().getStepZ());
        }
        return builder.bakeQuad();
    }
}
