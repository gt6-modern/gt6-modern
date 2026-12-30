// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.gt6modern.core.transport.ConstructionFoamState;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogFluidPipeFoam;
import org.gt6modern.neoforge.transport.CatalogTransportBlock;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Reload-owned foam shells; existing generated bare-pipe meshes remain untouched. */
public final class ConstructionFoamModels {
    static final int FOAM_TINT = 100;
    static final ModelProperty<ConstructionFoamState> FOAM = new ModelProperty<>();
    // Pinned CS.DYES_INT order, deliberately not modern DyeColor RGB values.
    private static final int[] COLORS = {0xff202020, 0xffff0000, 0xff00ff00, 0xff604000,
        0xff0000ff, 0xff800080, 0xff00ffff, 0xffc0c0c0, 0xff808080, 0xffffc0c0,
        0xff80ff80, 0xffffff00, 0xff8080ff, 0xffff00ff, 0xffff8000, 0xffffffff};
    private ConstructionFoamModels() { }

    static int tint(ConstructionFoamState foam, int index) {
        return index == FOAM_TINT && foam != null && foam.foamed() ? COLORS[foam.color()] : -1;
    }
    static boolean supports(CatalogTransportBlock block) {
        return block.definition().kind() == TransportKind.FLUID_PIPE && block.definition().diameterPixels() < 16;
    }
    static ResourceLocation texture(boolean dried, boolean owned) {
        return ResourceLocation.parse("gt6modern:block/legacy/standalone/iconsets/cfoam_"
            + (dried ? "hardened" : "fresh") + (owned ? "_owned" : ""));
    }
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        Gt6Blocks.catalogTransportBlocks().values().forEach(holder -> {
            if (holder.get() instanceof CatalogTransportBlock block && supports(block)) {
                event.register((state, world, pos, index) -> tint(world != null && pos != null
                    && world.getBlockEntity(pos) instanceof CatalogTransportBlockEntity host
                    ? host.foam().state() : null, index), block);
            }
        });
    }
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        Gt6Blocks.catalogTransportBlocks().values().forEach(holder -> {
            if (holder.get() instanceof CatalogTransportBlock block && supports(block))
                event.register((stack, index) -> tint(CatalogFluidPipeFoam.itemState(stack), index), block.asItem());
        });
    }
    public static void install(Map<ModelResourceLocation, BakedModel> models, Function<Material, TextureAtlasSprite> sprites) {
        var shell = new ArrayList<List<BakedQuad>>(4);
        for (int variant = 0; variant < 4; variant++) {
            var sprite = sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS, texture((variant & 2) != 0, (variant & 1) != 0)));
            shell.add(java.util.Arrays.stream(Direction.values()).map(side -> quad(side, sprite)).toList());
        }
        Gt6Blocks.catalogTransportBlocks().forEach((id, holder) -> {
            if (!(holder.get() instanceof CatalogTransportBlock block) || !supports(block)) return;
            for (var state : block.getStateDefinition().getPossibleStates())
                models.computeIfPresent(BlockModelShaper.stateToModelLocation(state), (key, original) -> new FoamModel(original, shell, null));
            models.computeIfPresent(ModelResourceLocation.inventory(id), (key, original) -> new FoamModel(original, shell, null));
        });
    }
    static final class FoamModel extends BakedModelWrapper<BakedModel> {
        private final List<List<BakedQuad>> shell;
        private final ConstructionFoamState itemFoam;
        FoamModel(BakedModel original, List<List<BakedQuad>> shell, ConstructionFoamState itemFoam) {
            super(original); this.shell = shell; this.itemFoam = itemFoam;
        }
        private ConstructionFoamState foam(ModelData data) { return data.has(FOAM) ? data.get(FOAM) : itemFoam; }
        @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
            ModelData base = originalModel.getModelData(level, pos, state, data);
            return level.getBlockEntity(pos) instanceof CatalogTransportBlockEntity host
                ? base.derive().with(FOAM, host.foam().state()).build() : base;
        }
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            return getQuads(state, side, random, ModelData.EMPTY, null);
        }
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
            var foam = foam(data);
            if (foam == null || !foam.foamed()) return originalModel.getQuads(state, side, random, data, type);
            var result = new ArrayList<BakedQuad>();
            if (!foam.dried() && (state == null || type == null
                    || originalModel.getRenderTypes(state, random, data).contains(type)))
                result.addAll(originalModel.getQuads(state, side, random, data, type));
            if (type == null || type == RenderType.cutout() || type == Sheets.cutoutBlockSheet()) {
                var faces = shell.get((foam.dried() ? 2 : 0) + (foam.owned() ? 1 : 0));
                // World cube faces participate in neighbor culling; inventory uses the unculled pass.
                if (state != null && side != null) result.add(faces.get(side.ordinal()));
                else if (state == null && side == null) result.addAll(faces);
            }
            return List.copyOf(result);
        }
        @Override public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            var foam = foam(data);
            if (foam == null || !foam.foamed()) return originalModel.getRenderTypes(state, random, data);
            return foam.dried() ? ChunkRenderTypeSet.of(RenderType.cutout())
                : ChunkRenderTypeSet.union(originalModel.getRenderTypes(state, random, data), ChunkRenderTypeSet.of(RenderType.cutout()));
        }
        @Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
            if (itemFoam == null || !itemFoam.foamed()) return originalModel.getRenderTypes(stack, fabulous);
            return List.of(Sheets.cutoutBlockSheet());
        }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            var foam = CatalogFluidPipeFoam.itemState(stack);
            if (!foam.foamed()) return originalModel.getRenderPasses(stack, fabulous);
            return List.of(new FoamModel(originalModel, shell, foam));
        }
        @Override public BakedModel applyTransform(net.minecraft.world.item.ItemDisplayContext context,
                com.mojang.blaze3d.vertex.PoseStack poses, boolean leftHand) {
            getTransforms().getTransform(context).apply(leftHand, poses); return this;
        }
        @Override public TextureAtlasSprite getParticleIcon(ModelData data) {
            var foam = foam(data);
            return foam != null && foam.foamed() ? shell.get((foam.dried() ? 2 : 0) + (foam.owned() ? 1 : 0)).getFirst().getSprite()
                : originalModel.getParticleIcon(data);
        }
    }
    static BakedQuad quad(Direction side, TextureAtlasSprite sprite) {
        var builder = new QuadBakingVertexConsumer();
        builder.setDirection(side); builder.setSprite(sprite); builder.setTintIndex(FOAM_TINT);
        builder.setShade(true); builder.setHasAmbientOcclusion(true);
        var face = FaceInfo.fromFacing(side);
        for (int i = 0; i < 4; i++) {
            var vertex = face.getVertexInfo(i);
            float x = vertex.xFace == FaceInfo.Constants.MAX_X ? 1 : 0;
            float y = vertex.yFace == FaceInfo.Constants.MAX_Y ? 1 : 0;
            float z = vertex.zFace == FaceInfo.Constants.MAX_Z ? 1 : 0;
            float u = switch (side) { case DOWN, UP, SOUTH -> x; case NORTH -> 1-x; case WEST -> z; case EAST -> 1-z; };
            float v = switch (side) { case DOWN -> 1-z; case UP -> z; default -> 1-y; };
            builder.addVertex(x, y, z).setColor(255, 255, 255, 255).setUv(sprite.getU(u), sprite.getV(v))
                .setLight(0).setNormal(side.getStepX(), side.getStepY(), side.getStepZ());
        }
        return builder.bakeQuad();
    }
}
