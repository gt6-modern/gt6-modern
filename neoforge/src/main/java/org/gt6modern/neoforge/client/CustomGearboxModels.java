// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.data.CustomGearboxAssets;
import org.gt6modern.neoforge.machine.CustomGearboxBlockEntity;

/** Reload-owned six-face source gear/axle presentation. Gameplay never imports this client class. */
public final class CustomGearboxModels {
    private static final ModelProperty<Integer> CONFIGURATION = new ModelProperty<>();
    private static final ModelProperty<Integer> ROTATIONS = new ModelProperty<>();
    private CustomGearboxModels() { }

    public static ModelData data(int configuration, int rotations) {
        return ModelData.builder().with(CONFIGURATION, configuration & 255).with(ROTATIONS, rotations & 127).build();
    }

    public static void install(Map<ModelResourceLocation, BakedModel> models,
            Function<Material, TextureAtlasSprite> sprites) {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!CustomGearboxAssets.handles(entry)) continue;
            var id = ResourceLocation.parse(entry.id().toString());
            int color = CompleteMaterialAppearance.require(MaterialId.parse(entry.materialId())).argb();
            models.computeIfPresent(new ModelResourceLocation(id, ""),
                (key, original) -> new GearboxModel(original, color, sprites, false, 0));
            models.computeIfPresent(ModelResourceLocation.inventory(id),
                (key, original) -> new GearboxModel(original, color, sprites, true, 0));
        }
    }

    /** Exact pin3703 getTexture2 selection: axle is X=1/Y=2/Z=3; bit6 enables animation. */
    static List<String> faceTextures(int configuration, int rotations, Direction side) {
        int axle = configuration >>> 6 & 3;
        boolean axleFace = axle == switch (side.getAxis()) { case X -> 1; case Y -> 2; case Z -> 3; };
        String base = axleFace ? "gearbox_axle" : "gearbox";
        if ((configuration & 1 << side.get3DDataValue()) == 0) return List.of(base);
        String gear = (rotations & 64) == 0 ? "gear"
            : (rotations & 1 << side.get3DDataValue()) != 0 ? "gear_clockwise" : "gear_counterclockwise";
        return List.of(base, gear);
    }

    static List<BakedQuad> mesh(int configuration, int rotations, int color,
            Function<Material, TextureAtlasSprite> sprites) {
        var result = new ArrayList<BakedQuad>(12);
        for (Direction side : Direction.values()) {
            int layer = 0;
            for (String name : faceTextures(configuration, rotations, side)) {
                var sprite = sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS,
                    ResourceLocation.parse(CustomGearboxAssets.TEXTURE_ROOT + name)));
                result.add(quad(side, layer++ != 0, color, sprite));
            }
        }
        return List.copyOf(result);
    }

    static BakedQuad quad(Direction side, boolean overlay, int color, TextureAtlasSprite sprite) {
        float lo = overlay ? -.0001F : 0, hi = overlay ? 1.0001F : 1;
        float[][] points = switch (side) {
            case DOWN -> new float[][]{{0,lo,1},{0,lo,0},{1,lo,0},{1,lo,1}};
            case UP -> new float[][]{{0,hi,0},{0,hi,1},{1,hi,1},{1,hi,0}};
            case NORTH -> new float[][]{{1,0,lo},{0,0,lo},{0,1,lo},{1,1,lo}};
            case SOUTH -> new float[][]{{0,0,hi},{1,0,hi},{1,1,hi},{0,1,hi}};
            case WEST -> new float[][]{{lo,0,0},{lo,0,1},{lo,1,1},{lo,1,0}};
            case EAST -> new float[][]{{hi,0,1},{hi,0,0},{hi,1,0},{hi,1,1}};
        };
        var builder = new QuadBakingVertexConsumer();
        builder.setDirection(side); builder.setSprite(sprite); builder.setShade(true);
        builder.setHasAmbientOcclusion(false);
        // Consistent outward-facing UV orientation is essential: mirroring one face would
        // exchange the visible clockwise/counterclockwise meanings of the source sprites.
        for (int i = 0; i < 4; i++) {
            float[] p = points[i];
            builder.addVertex(p[0], p[1], p[2])
                .setColor(color >>> 16 & 255, color >>> 8 & 255, color & 255, color >>> 24)
                .setUv(sprite.getU(i == 0 || i == 3 ? 0 : 1), sprite.getV(i < 2 ? 1 : 0))
                .setLight(0).setNormal(side.getStepX(), side.getStepY(), side.getStepZ());
        }
        return builder.bakeQuad();
    }

    private static final class GearboxModel extends BakedModelWrapper<BakedModel> {
        private final int color;
        private final Function<Material, TextureAtlasSprite> sprites;
        private final List<BakedQuad> itemQuads;
        private final ItemOverrides overrides;
        GearboxModel(BakedModel original, int color, Function<Material, TextureAtlasSprite> sprites,
                boolean inventory, int configuration) {
            super(original); this.color = color; this.sprites = sprites;
            itemQuads = mesh(configuration, 0, color, sprites);
            overrides = !inventory ? ItemOverrides.EMPTY : new ItemOverrides() {
                @Override public BakedModel resolve(BakedModel model, ItemStack stack,
                        @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
                    int config = 0; var custom = stack.get(DataComponents.CUSTOM_DATA);
                    if (custom != null) {
                        var tag = custom.copyTag().getCompound("CustomGearbox");
                        int value = tag.getInt("Configuration");
                        if (tag.contains("Version", net.minecraft.nbt.Tag.TAG_INT)
                            && tag.contains("Configuration", net.minecraft.nbt.Tag.TAG_INT)
                            && tag.getInt("Version") == 1 && value >= 0 && value <= 255) config = value;
                    }
                    return config == 0 ? GearboxModel.this : new GearboxModel(originalModel, color, sprites, false, config);
                }
            };
        }
        @Override public ModelData getModelData(BlockAndTintGetter world, BlockPos pos, BlockState state, ModelData input) {
            int configuration = 0, rotations = 0;
            if (world.getBlockEntity(pos) instanceof CustomGearboxBlockEntity gearbox) {
                configuration = gearbox.configuration(); rotations = gearbox.rotationData();
            }
            return input.derive().with(CONFIGURATION, configuration & 255).with(ROTATIONS, rotations & 127).build();
        }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return side == null ? itemQuads : List.of();
        }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                ModelData modelData, @Nullable RenderType renderType) {
            if (side != null) return List.of();
            Integer config = modelData.get(CONFIGURATION), rotations = modelData.get(ROTATIONS);
            return config == null || rotations == null ? itemQuads : mesh(config, rotations, color, sprites);
        }
        @Override public ItemOverrides getOverrides() { return overrides; }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
        @Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
            return List.of(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        }
        @Override public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            return ChunkRenderTypeSet.of(RenderType.cutoutMipped());
        }
        @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
            originalModel.applyTransform(context, pose, left); return this;
        }
        @Override public TextureAtlasSprite getParticleIcon() { return itemQuads.getFirst().getSprite(); }
        @Override public TextureAtlasSprite getParticleIcon(ModelData data) { return getParticleIcon(); }
    }
}
