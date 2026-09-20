// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import javax.annotation.Nullable;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.tool.MoldState;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.material.MaterialId;

/** Reload-owned dedicated models for existing Mold/Basin identities. */
public final class ToolMoldModels {
    private static final ModelProperty<Integer> SHAPE = new ModelProperty<>();
    private static final ModelProperty<MoldState.Snapshot> THERMAL = new ModelProperty<>();
    private static final MoldState.Snapshot EMPTY = new MoldState.Snapshot(1, 293, Optional.empty(), Optional.empty(), false);
    private ToolMoldModels() {}
    /** The world-model adapter derives this immutable view from the existing BE snapshot. */
    public static ModelData data(int shape, MoldState.Snapshot state) {
        return ModelData.builder().with(SHAPE, shape).with(THERMAL, state).build();
    }
    public static void install(Map<ModelResourceLocation, BakedModel> models,
            Function<Material, TextureAtlasSprite> sprites) {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            boolean basin = entry.legacyClass().equals("MultiTileEntityBasin");
            if (!basin && !entry.legacyClass().equals("MultiTileEntityMold")) continue;
            var id = ResourceLocation.parse(entry.id().toString());
            var vessel = ToolThermalCatalog.require(entry).material().materialId();
            models.computeIfPresent(new ModelResourceLocation(id, ""),
                (key, original) -> new VesselModel(original, basin, vessel, sprites, false, 0));
            models.computeIfPresent(ModelResourceLocation.inventory(id),
                (key, original) -> new VesselModel(original, basin, vessel, sprites, true, 0));
        }
    }
    private static final class VesselModel extends BakedModelWrapper<BakedModel> {
        private final boolean basin;
        private final MaterialId vessel;
        private final Function<Material, TextureAtlasSprite> sprites;
        private final List<BakedQuad> shell;
        private final ItemOverrides overrides;
        private int lastItemShape;
        private BakedModel lastItemModel;
        VesselModel(BakedModel original, boolean basin, MaterialId vessel,
                Function<Material, TextureAtlasSprite> sprites, boolean inventory, int shape) {
            super(original);
            this.basin = basin;
            this.vessel = vessel;
            this.sprites = sprites;
            shell = mesh(shape, EMPTY);
            lastItemShape = shape;
            lastItemModel = this;
            overrides = !inventory ? ItemOverrides.EMPTY : new ItemOverrides() {
                @Override public BakedModel resolve(BakedModel model, ItemStack stack,
                        @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
                    int shape = 0;
                    var custom = stack.get(DataComponents.CUSTOM_DATA);
                    if (!basin && custom != null) {
                        var configuration = custom.copyTag().getCompound("ToolMold");
                        if (configuration.getInt("Version") == 1) shape = configuration.getInt("Shape");
                    }
                    if (shape != lastItemShape) {
                        lastItemShape = shape;
                        lastItemModel = new VesselModel(original, basin, vessel, sprites, false, shape);
                    }
                    return lastItemModel;
                }
            };
        }
        private List<BakedQuad> mesh(int shape, MoldState.Snapshot state) {
            return ToolMoldMesh.bakeTextured(basin, shape, vessel, state,
                path -> sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS, ResourceLocation.parse(path))));
        }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return side == null ? shell : List.of();
        }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                ModelData data, @Nullable RenderType renderType) {
            if (side != null) return List.of();
            var shape = data.get(SHAPE);
            var thermal = data.get(THERMAL);
            return shape == null || thermal == null ? shell : mesh(shape, thermal);
        }
        @Override public ItemOverrides getOverrides() { return overrides; }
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
        @Override public TextureAtlasSprite getParticleIcon() { return shell.getFirst().getSprite(); }
        @Override public TextureAtlasSprite getParticleIcon(ModelData data) { return getParticleIcon(); }
    }
}
