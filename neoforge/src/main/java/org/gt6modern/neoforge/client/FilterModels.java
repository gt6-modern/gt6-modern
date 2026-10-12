// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.machine.FilterModelData;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Physical-world double-facing models for the four source Filter registrations only. */
public final class FilterModels {
    private static final Map<ResourceLocation, String> TEXTURES = Map.of(
        ResourceLocation.parse("gt6modern:machine/storage_item/30256"), "filter_slots",
        ResourceLocation.parse("gt6modern:machine/storage_item/30257"), "filter_slots",
        ResourceLocation.parse("gt6modern:machine/storage_item/30258"), "filter_slots",
        ResourceLocation.parse("gt6modern:machine/storage_item/30259"), "filter_prefix");

    private FilterModels() { }

    public static void install(Map<ModelResourceLocation, BakedModel> models,
            Function<Material, TextureAtlasSprite> sprites) {
        // Owned by this baking event: all states/slot IDs share at most 36 pairs per family.
        // The next resource reload constructs new caches and resolves its own atlas sprites.
        var families = new HashMap<String, FamilyMeshes>();
        TEXTURES.forEach((id, texture) -> {
            var holder = Gt6Blocks.machineBlocks().get(id);
            if (holder == null || !(holder.get() instanceof MachineBlock block)) return;
            for (var state : block.getStateDefinition().getPossibleStates()) {
                models.computeIfPresent(BlockModelShaper.stateToModelLocation(state), (key, original) ->
                    new WorldModel(original, families.computeIfAbsent(texture, family -> new FamilyMeshes(
                        family, CompleteMaterialAppearance.require(MaterialId.parse(block.entry().materialId())).argb(),
                        sprites))));
            }
        });
    }

    private static final class WorldModel extends BakedModelWrapper<BakedModel> {
        private final FamilyMeshes meshes;

        WorldModel(BakedModel original, FamilyMeshes meshes) {
            super(original);
            this.meshes = meshes;
        }

        @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                RandomSource random, ModelData data, @Nullable RenderType type) {
            Direction front = data.get(FilterModelData.FRONT);
            Direction second = data.get(FilterModelData.SECOND);
            if (state == null || front == null || second == null) {
                return originalModel.getQuads(state, side, random, data, type);
            }
            // Every full-cube boundary face has its physical cullface, with no unculled copy.
            if (side == null || (type != null && type != RenderType.cutoutMipped())) return List.of();
            return meshes.faces(front, second).get(side);
        }

        @Override public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            return data.get(FilterModelData.FRONT) == null || data.get(FilterModelData.SECOND) == null
                ? originalModel.getRenderTypes(state, random, data)
                : ChunkRenderTypeSet.of(RenderType.cutoutMipped());
        }
        // Item entries, transforms, particle sprites, AO and all other defaults stay original.
    }

    private static final class FamilyMeshes {
        private final Map<String, TextureAtlasSprite> sprites = new HashMap<>();
        private final int color;
        private final Map<Integer, Map<Direction, List<BakedQuad>>> pairs = new HashMap<>();

        FamilyMeshes(String family, int color, Function<Material, TextureAtlasSprite> atlas) {
            this.color = color;
            for (String layer : List.of("colored", "overlay")) for (String face : List.of("in", "out", "side")) {
                String suffix = layer + "/" + face;
                sprites.put(suffix, atlas.apply(new Material(TextureAtlas.LOCATION_BLOCKS,
                    ResourceLocation.parse("gt6modern:block/machine/extenders/" + family + "/" + suffix))));
            }
        }

        synchronized Map<Direction, List<BakedQuad>> faces(Direction front, Direction second) {
            int pair = front.get3DDataValue() * 6 + second.get3DDataValue();
            return pairs.computeIfAbsent(pair, ignored -> {
                var faces = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
                for (Direction face : Direction.values()) {
                    // MultiTileEntityExtender#getTexture2: front wins even when both facings coincide.
                    String role = face == front ? "in" : face == second ? "out" : "side";
                    faces.put(face, List.of(quad(face, color, sprites.get("colored/" + role)),
                        quad(face, -1, sprites.get("overlay/" + role))));
                }
                return Map.copyOf(faces);
            });
        }
    }

    private static BakedQuad quad(Direction side, int color, TextureAtlasSprite sprite) {
        var builder = new QuadBakingVertexConsumer();
        builder.setDirection(side);
        builder.setSprite(sprite);
        // Color is already in the vertices; tinting again would multiply it twice.
        builder.setTintIndex(-1);
        builder.setShade(true);
        builder.setHasAmbientOcclusion(true);
        // Vanilla cube winding/UV orientation on physical axes, never the original model's rotation.
        FaceInfo face = FaceInfo.fromFacing(side);
        for (int index = 0; index < 4; index++) {
            var vertex = face.getVertexInfo(index);
            float x = vertex.xFace == FaceInfo.Constants.MAX_X ? 1 : 0;
            float y = vertex.yFace == FaceInfo.Constants.MAX_Y ? 1 : 0;
            float z = vertex.zFace == FaceInfo.Constants.MAX_Z ? 1 : 0;
            float u = index == 0 || index == 1 ? 0 : 1;
            float v = index == 0 || index == 3 ? 0 : 1;
            builder.addVertex(x, y, z)
                .setColor((color >>> 16) & 255, (color >>> 8) & 255, color & 255, color >>> 24)
                .setUv(sprite.getU(u), sprite.getV(v)).setLight(0)
                .setNormal(side.getStepX(), side.getStepY(), side.getStepZ());
        }
        return builder.bakeQuad();
    }
}
