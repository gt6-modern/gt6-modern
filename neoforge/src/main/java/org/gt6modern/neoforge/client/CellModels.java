// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.Map;
import java.util.List;
import java.util.function.Function;
import javax.annotation.Nullable;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.CatalogFluidStorageBlock;
import org.gt6modern.neoforge.machine.CatalogFluidStorageBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Reload-owned Cell inventory and placed-state model binding. */
public final class CellModels {
    private static final ModelProperty<FluidStack> FLUID = new ModelProperty<>();
    private CellModels() { }
    public static void install(Map<ModelResourceLocation, BakedModel> models,
            Function<Material, TextureAtlasSprite> sprites) {
        Function<ResourceLocation, TextureAtlasSprite> atlas = texture ->
            sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS, texture));
        Gt6Blocks.machineBlocks().forEach((id, holder) -> {
            if (!(holder.get() instanceof CatalogFluidStorageBlock block)
                    || !block.entry().legacyClass().equals("MultiTileEntityCell")) return;
            var material = MaterialId.parse(block.entry().materialId());
            models.computeIfPresent(ModelResourceLocation.inventory(id),
                (key, original) -> new CellModel(original, material, atlas));
            for (var state : block.getStateDefinition().getPossibleStates()) {
                models.computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                    (key, original) -> new CellModel(original, material, atlas));
            }
        });
    }

    private static final class CellModel extends MeshModel {
        private final MaterialId material;
        private final Function<ResourceLocation, TextureAtlasSprite> sprites;
        private final ItemOverrides overrides;
        // One last state per reload-owned model avoids per-frame allocation without unbounded state caches.
        private FluidStack cachedFluid = FluidStack.EMPTY;
        private MeshModel cachedModel;

        CellModel(BakedModel original, MaterialId material,
                  Function<ResourceLocation, TextureAtlasSprite> sprites) {
            super(original, mesh(material, FluidStack.EMPTY, sprites), sprites);
            this.material = material;
            this.sprites = sprites;
            cachedModel = new MeshModel(original, quads, sprites);
            overrides = new ItemOverrides() {
                @Override public BakedModel resolve(BakedModel model, ItemStack stack,
                        @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
                    var fluid = FluidUtil.getFluidHandler(stack).map(handler -> handler.getFluidInTank(0))
                        .orElse(FluidStack.EMPTY);
                    return modelFor(fluid);
                }
            };
        }

        private synchronized MeshModel modelFor(FluidStack fluid) {
            if (!(fluid.isEmpty() && cachedFluid.isEmpty())
                    && !FluidStack.isSameFluidSameComponents(fluid, cachedFluid)) {
                cachedFluid = fluid.isEmpty() ? FluidStack.EMPTY : fluid.copyWithAmount(1);
                cachedModel = new MeshModel(originalModel, mesh(material, cachedFluid, sprites), sprites);
            }
            return cachedModel;
        }

        @Override public ItemOverrides getOverrides() { return overrides; }

        @Override public ModelData getModelData(BlockAndTintGetter world, BlockPos pos,
                BlockState state, ModelData incoming) {
            var fluid = world.getBlockEntity(pos) instanceof CatalogFluidStorageBlockEntity cell
                ? cell.fluidHandler(Direction.UP).getFluidInTank(0).copy() : FluidStack.EMPTY;
            return incoming.derive().with(FLUID, fluid).build();
        }

        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                RandomSource random, ModelData data, @Nullable RenderType type) {
            if (side != null) return List.of();
            var fluid = data.get(FLUID);
            return modelFor(fluid == null ? FluidStack.EMPTY : fluid).quads;
        }
    }

    private static List<BakedQuad> mesh(MaterialId material, FluidStack fluid,
            Function<ResourceLocation, TextureAtlasSprite> sprites) {
        return CellFluidMesh.bake(material, fluid, sprites,
            actual -> IClientFluidTypeExtensions.of(actual.getFluid()));
    }

    private static class MeshModel extends BakedModelWrapper<BakedModel> {
        protected final List<BakedQuad> quads;
        private final TextureAtlasSprite particle;
        MeshModel(BakedModel original, List<BakedQuad> quads,
                  Function<ResourceLocation, TextureAtlasSprite> sprites) {
            super(original);
            this.quads = quads;
            particle = sprites.apply(ResourceLocation.parse("gt6modern:block/machine/cell/colored/sides"));
        }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                RandomSource random) { return side == null ? quads : List.of(); }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                RandomSource random, ModelData data, @Nullable RenderType type) {
            return getQuads(state, side, random);
        }
        @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
        @Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
            return List.of(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        }
        @Override public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            return ChunkRenderTypeSet.of(RenderType.translucent());
        }
        @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
            originalModel.applyTransform(context, pose, left);
            return this;
        }
        @Override public TextureAtlasSprite getParticleIcon() { return particle; }
        @Override public TextureAtlasSprite getParticleIcon(ModelData data) { return particle; }
    }
}
