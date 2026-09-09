// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.Map;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.function.Function;
import javax.annotation.Nullable;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.BlockAndTintGetter;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;
import org.gt6modern.neoforge.machine.ToolCoinBlockEntity;

/** Reload-owned read-only model binding for the existing coin registration. */
public final class CoinModels {
    private static final ResourceLocation COIN = ResourceLocation.parse("gt6modern:machine/placeable/32700");
    private CoinModels() { }

    public static void install(Map<ModelResourceLocation, BakedModel> models,
                               Function<Material, TextureAtlasSprite> sprites) {
        var face = sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS,
            ResourceLocation.parse("gt6modern:block/legacy/standalone/iconsets/coin")));
        var side = sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS,
            ResourceLocation.parse("gt6modern:block/legacy/standalone/iconsets/coin_side")));
        models.computeIfPresent(ModelResourceLocation.inventory(COIN),
            (key, original) -> new InventoryModel(original, face, side));
        models.replaceAll((key, original) -> key.id().equals(COIN) && !key.variant().equals("inventory")
            ? new WorldModel(original, face, side) : original);
    }

    private static final class WorldModel extends BakedModelWrapper<BakedModel> {
        private static final ModelProperty<List<BakedQuad>> FACES = new ModelProperty<>();
        private final TextureAtlasSprite face;
        private final TextureAtlasSprite side;

        WorldModel(BakedModel original, TextureAtlasSprite face, TextureAtlasSprite side) {
            super(original);
            this.face = face;
            this.side = side;
        }

        @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos pos,
                BlockState state, ModelData incoming) {
            // Snapshot the owner-synchronized state once for chunk baking, never mutate the BE.
            List<BakedQuad> faces = List.of();
            if (level.getBlockEntity(pos) instanceof ToolCoinBlockEntity coin) {
                var value = coin.coinState();
                if (value.isPresent()) faces = CoinPatternMesh.world(value.get(), coin.stackSizes(), face, side);
            }
            return incoming.derive().with(FACES, List.copyOf(faces)).build();
        }

        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                RandomSource random) { return List.of(); }

        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                RandomSource random, ModelData data, @Nullable RenderType type) {
            var faces = data.get(FACES);
            return side == null && faces != null ? faces : List.of();
        }

        @Override public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            return ChunkRenderTypeSet.of(RenderType.translucent());
        }
        @Override public TextureAtlasSprite getParticleIcon() { return face; }
        @Override public TextureAtlasSprite getParticleIcon(ModelData data) { return face; }
    }

    private static final class InventoryModel extends MeshModel {
        private final ItemOverrides overrides;
        private final Map<CoinItemState, MeshModel> states = new LinkedHashMap<>(16, .75F, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<CoinItemState, MeshModel> entry) {
                return size() > 64;
            }
        };

        InventoryModel(BakedModel original, TextureAtlasSprite face, TextureAtlasSprite side) {
            super(original, face, CoinPatternMesh.inventory((CoinItemState) null, face, side));
            overrides = new ItemOverrides() {
                @Override public BakedModel resolve(BakedModel model, ItemStack stack,
                        @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
                    var value = CoinItemStateAdapter.read(stack).orElse(null);
                    if (value == null) return InventoryModel.this;
                    synchronized (states) {
                        return states.computeIfAbsent(value, state -> new MeshModel(original, face,
                            CoinPatternMesh.inventory(state, face, side)));
                    }
                }
            };
        }
        @Override public ItemOverrides getOverrides() { return overrides; }
    }

    private static class MeshModel extends BakedModelWrapper<BakedModel> {
        private final TextureAtlasSprite face;
        private final List<BakedQuad> quads;
        MeshModel(BakedModel original, TextureAtlasSprite face, List<BakedQuad> quads) {
            super(original);
            this.face = face;
            this.quads = quads;
        }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return side == null ? quads : List.of();
        }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                RandomSource random, ModelData data, @Nullable RenderType type) {
            return getQuads(state, side, random);
        }
        @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
        @Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
            return List.of(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        }
        @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
            originalModel.applyTransform(context, pose, left);
            return this;
        }
        @Override public TextureAtlasSprite getParticleIcon() { return face; }
        @Override public TextureAtlasSprite getParticleIcon(ModelData data) { return face; }
    }
}
