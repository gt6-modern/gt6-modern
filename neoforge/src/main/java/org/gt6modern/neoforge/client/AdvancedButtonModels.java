// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.machine.control.AdvancedButtonState;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.machine.AdvancedButtonBlock;
import org.gt6modern.neoforge.machine.AdvancedButtonCodec;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Reload-owned, immutable button mesh selection. No live block entity is read during getQuads. */
public final class AdvancedButtonModels {
    static final int[] FAMILY_COUNTS = {1, 10, 26, 11, 8, 16, 22};
    private static final ResourceLocation ID = ResourceLocation.parse("gt6modern:machine/placeable/32711");
    private static final ModelProperty<Visual> VISUAL = new ModelProperty<>();
    record Visual(int family, int index, boolean on) { }
    private static final Visual DEFAULT = new Visual(0, 0, false);
    private AdvancedButtonModels() { }

    static Visual visual(AdvancedButtonState.Snapshot snapshot) {
        return new Visual(snapshot.designType(), snapshot.designIndex(), snapshot.active() != snapshot.glowInverted());
    }
    public static void install(Map<ModelResourceLocation, BakedModel> models, Function<Material, TextureAtlasSprite> sprites) {
        var holder = Gt6Blocks.machineBlocks().get(ID);
        if (holder == null || !(holder.get() instanceof AdvancedButtonBlock block)) return;
        var meshes = new Meshes(CompleteMaterialAppearance.require(MaterialId.parse(block.entry().materialId())).argb(), sprites);
        for (var state : block.getStateDefinition().getPossibleStates()) {
            models.computeIfPresent(BlockModelShaper.stateToModelLocation(state), (key, original) -> new ButtonModel(original, meshes, DEFAULT));
        }
        models.computeIfPresent(ModelResourceLocation.inventory(ID), (key, original) -> new ButtonModel(original, meshes, DEFAULT));
    }
    private static final class ButtonModel extends BakedModelWrapper<BakedModel> {
        private final Meshes meshes;
        private final Visual itemVisual;
        ButtonModel(BakedModel original, Meshes meshes, Visual itemVisual) {
            super(original); this.meshes = meshes; this.itemVisual = itemVisual;
        }
        @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
            Visual visual = DEFAULT;
            if (level.getBlockEntity(pos) instanceof MachineBlockEntity host && host.advancedButton() != null
                    && !host.advancedButton().unreadable()) visual = visual(host.advancedButton().snapshot());
            return data.derive().with(VISUAL, visual).build();
        }
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            return getQuads(state, side, random, ModelData.EMPTY, null);
        }
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
            // Thin geometry is not a full-block boundary; never cull it as a neighboring cube face.
            if (side != null || type != null && type != RenderType.cutout() && type != net.minecraft.client.renderer.Sheets.cutoutBlockSheet()) return List.of();
            Direction facing = state != null && state.hasProperty(AdvancedButtonBlock.BUTTON_FACING)
                ? state.getValue(AdvancedButtonBlock.BUTTON_FACING) : Direction.NORTH;
            Visual value = data.get(VISUAL);
            return meshes.quads(facing, value == null ? itemVisual : value);
        }
        @Override public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            return ChunkRenderTypeSet.of(RenderType.cutout());
        }
        @Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
            return List.of(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            Visual value = DEFAULT;
            var custom = stack.get(DataComponents.CUSTOM_DATA);
            if (custom != null) {
                var raw = custom.copyTag().get("gt6modern_advanced_button");
                if (raw instanceof net.minecraft.nbt.CompoundTag root
                        && root.getAllKeys().equals(Set.of("schema_version", "machine_id", "advanced_button"))
                        && root.contains("schema_version", Tag.TAG_INT) && root.getInt("schema_version") == 1
                        && ID.toString().equals(root.getString("machine_id")) && root.contains("advanced_button", Tag.TAG_COMPOUND)) {
                    value = AdvancedButtonCodec.load(root.getCompound("advanced_button"))
                        .map(decoded -> visual(decoded.state().snapshot())).orElse(DEFAULT);
                }
            }
            return List.of(new ButtonModel(originalModel, meshes, value));
        }
        @Override public BakedModel applyTransform(net.minecraft.world.item.ItemDisplayContext context,
                com.mojang.blaze3d.vertex.PoseStack poses, boolean leftHand) {
            getTransforms().getTransform(context).apply(leftHand, poses); return this;
        }
    }
    private static final class Meshes {
        private final TextureAtlasSprite[][][][] sprites = new TextureAtlasSprite[7][][][];
        private final int color;
        private final Map<Integer, List<BakedQuad>> cache = new ConcurrentHashMap<>();
        Meshes(int color, Function<Material, TextureAtlasSprite> atlas) {
            this.color = color;
            String[] layers = {"colored", "overlay", "glowing", "glowverlay"};
            for (int family = 0; family < FAMILY_COUNTS.length; family++) {
                sprites[family] = new TextureAtlasSprite[FAMILY_COUNTS[family]][2][4];
                for (int index = 0; index < FAMILY_COUNTS[family]; index++) for (int on = 0; on < 2; on++) for (int layer = 0; layer < 4; layer++) {
                    sprites[family][index][on][layer] = atlas.apply(new Material(TextureAtlas.LOCATION_BLOCKS,
                        ResourceLocation.parse("gt6modern:block/machine/advanced_button/" + family + "/" + index + "/"
                            + layers[layer] + (on == 1 ? "_on" : "_off"))));
                }
            }
        }
        List<BakedQuad> quads(Direction facing, Visual visual) {
            int key = (((visual.family() * 26 + visual.index()) * 2 + (visual.on() ? 1 : 0)) * 6) + facing.ordinal();
            return cache.computeIfAbsent(key, ignored -> {
                var result = new ArrayList<BakedQuad>(24);
                for (int layer = 0; layer < 4; layer++) for (Direction side : Direction.values()) {
                    result.add(quad(facing, side, layer % 2 == 0 ? color : -1, layer >= 2,
                        sprites[visual.family()][visual.index()][visual.on() ? 1 : 0][layer]));
                }
                return List.copyOf(result);
            });
        }
    }
    static BakedQuad quad(Direction facing, Direction side, int color, boolean glowing, TextureAtlasSprite sprite) {
        var builder = new QuadBakingVertexConsumer();
        builder.setDirection(side); builder.setSprite(sprite); builder.setTintIndex(-1);
        builder.setShade(!glowing); builder.setHasAmbientOcclusion(!glowing);
        float[] min = {.25F, .25F, .25F}, max = {.75F, .75F, .75F};
        int axis = facing.getAxis().ordinal();
        min[axis] = facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? .875F : 0;
        max[axis] = min[axis] + .125F;
        FaceInfo face = FaceInfo.fromFacing(side);
        for (int i = 0; i < 4; i++) {
            var vertex = face.getVertexInfo(i);
            float x = vertex.xFace == FaceInfo.Constants.MAX_X ? max[0] : min[0];
            float y = vertex.yFace == FaceInfo.Constants.MAX_Y ? max[1] : min[1];
            float z = vertex.zFace == FaceInfo.Constants.MAX_Z ? max[2] : min[2];
            // Vanilla world-aligned, bounds-cropped UVs match legacy RenderBlocks thin-box mapping.
            float u = switch (side) { case DOWN, UP, SOUTH -> x; case NORTH -> 1-x; case WEST -> z; case EAST -> 1-z; };
            float v = switch (side) { case DOWN -> min[2] + max[2] - z; case UP -> z; default -> 1-y; };
            builder.addVertex(x, y, z).setColor((color >>> 16) & 255, (color >>> 8) & 255, color & 255, color >>> 24)
                .setUv(sprite.getU(u), sprite.getV(v)).setLight(glowing ? 0x00f000f0 : 0)
                .setNormal(side.getStepX(), side.getStepY(), side.getStepZ());
        }
        return builder.bakeQuad();
    }
}
