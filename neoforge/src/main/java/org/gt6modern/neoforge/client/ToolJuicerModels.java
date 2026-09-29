// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.Map;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

/** Juicer-specific baked-model binding, wired via {@link Gt6Client#BAKED_MODEL_INSTALLERS}. */
public final class ToolJuicerModels {
    private ToolJuicerModels() { }
    public static void install(Map<ModelResourceLocation, BakedModel> models,
            Function<Material, TextureAtlasSprite> sprites) {
        var id = ResourceLocation.parse("gt6modern:machine/tool_machine/32722");
        models.computeIfPresent(new ModelResourceLocation(id, ""),
            (key, original) -> new JuicerModel(original, sprites));
        models.computeIfPresent(ModelResourceLocation.inventory(id),
            (key, original) -> new JuicerModel(original, sprites));
    }
    private static final class JuicerModel extends BakedModelWrapper<BakedModel> {
        private final List<BakedQuad> quads;
        JuicerModel(BakedModel original, Function<Material, TextureAtlasSprite> sprites) {
            super(original);
            quads = ToolJuicerMesh.bake(java.util.Optional.empty(), 0xffdc8246,
                path -> sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS, ResourceLocation.parse(path))), ignored -> null);
        }
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            return side == null ? quads : List.of();
        }
        @Override public TextureAtlasSprite getParticleIcon() { return quads.getFirst().getSprite(); }
    }
}
