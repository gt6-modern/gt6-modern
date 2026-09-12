// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashMap;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Requires the full E04 registered testedMod, never the F08 minimal model lane. */
class ToolMoldWorldModelTest {
    // Follow NeoForge's chunk-render pipeline: cached BE data enters BakedModel#getModelData.
    @Test void actualUpdateTagsChangeTheCarvedWorldCells() {
        var fixture = fixture();
        for (int cell : new int[]{0, 24}) {
            fixture.entity.handleUpdateTag(tag(1 << cell, false), RegistryAccess.EMPTY);
            var quads = fixture.quads();
            assertFalse(quads.isEmpty(), "Actual world model returned no vessel faces");
            float x = (2 + cell / 5 * 2.4F) / 16F, z = (2 + cell % 5 * 2.4F) / 16F;
            assertFalse(quads.stream().anyMatch(q -> gridTop(q, x, z)), "Updated carved cell remained covered by the world model");
            int other = cell == 0 ? 24 : 0;
            assertTrue(quads.stream().anyMatch(q -> gridTop(q, (2 + other / 5 * 2.4F) / 16F,
                (2 + other % 5 * 2.4F) / 16F)), "Uncarved cell was lost during update replacement");
        }
    }
    // Actual synchronized content/output replacement must drive phase height, not static shell data.
    @Test void actualUpdateTagsChangeTheWorldContentsPhase() {
        var fixture = fixture();
        for (boolean molten : new boolean[]{true, false}) {
            fixture.entity.handleUpdateTag(tag(1, molten), RegistryAccess.EMPTY);
            float height = (molten ? 3 : 2) / 16F - .005F;
            assertTrue(fixture.quads().stream().anyMatch(q -> q.getDirection() == Direction.UP
                && Math.abs(Float.intBitsToFloat(q.getVertices()[1]) - height) < .000001F),
                "Actual BE thermal update did not reach its world surface");
        }
    }
    private static boolean gridTop(BakedQuad quad, float x, float z) {
        if (quad.getDirection() != Direction.UP || Float.intBitsToFloat(quad.getVertices()[1]) != 3 / 16F) return false;
        float minX = 1, minZ = 1;
        for (int index = 0; index < 4; index++) {
            minX = Math.min(minX, Float.intBitsToFloat(quad.getVertices()[index * IQuadTransformer.STRIDE]));
            minZ = Math.min(minZ, Float.intBitsToFloat(quad.getVertices()[index * IQuadTransformer.STRIDE + 2]));
        }
        return Math.abs(minX - x) < .000001F && Math.abs(minZ - z) < .000001F;
    }
    private static CompoundTag tag(int shape, boolean molten) {
        var data = new CompoundTag();
        data.putInt("Version", 1);
        data.putInt("Shape", shape);
        data.putLong("Kelvin", molten ? 2200 : 293);
        var material = new CompoundTag();
        material.putString("Material", "gt6modern:steel");
        material.putLong("Units", 72072000);
        if (molten) {
            data.put("Content", material);
        } else {
            var consumed = material.copy();
            consumed.putLong("Units", 0);
            data.put("Content", consumed);
            data.put("Output", material);
        }
        var tag = new CompoundTag();
        tag.put("ToolMold", data);
        return tag;
    }
    private static Fixture fixture() {
        var id = ResourceLocation.parse("gt6modern:machine/tool_machine/1055");
        var state = Gt6Blocks.machineBlocks().get(id).get().defaultBlockState();
        var entity = new ToolMoldBlockEntity(BlockPos.ZERO, state);
        // BE, NBT decoder, model and quads are real; the proxy supplies the render view only.
        var world = (BlockAndTintGetter) java.lang.reflect.Proxy.newProxyInstance(
            BlockAndTintGetter.class.getClassLoader(), new Class<?>[]{BlockAndTintGetter.class},
            (proxy, method, args) -> {
                if (method.getName().equals("getBlockEntity")) return entity;
                throw new UnsupportedOperationException(method.toString());
            });
        var key = new ModelResourceLocation(id, "");
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        models.put(key, new EmptyModel());
        ToolMoldModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        return new Fixture(entity, state, world, models.get(key));
    }
    private record Fixture(ToolMoldBlockEntity entity, BlockState state, BlockAndTintGetter world, BakedModel model) {
        List<BakedQuad> quads() {
            ModelData cachedBlockEntityData = entity.getModelData();
            return model.getQuads(state, null, RandomSource.create(0),
                model.getModelData(world, BlockPos.ZERO, state, cachedBlockEntityData), null);
        }
    }
    private static final class EmptyModel implements BakedModel {
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) { return List.of(); }
        public boolean useAmbientOcclusion() { return true; }
        public boolean isGui3d() { return true; }
        public boolean usesBlockLight() { return true; }
        public boolean isCustomRenderer() { return false; }
        public TextureAtlasSprite getParticleIcon() { return UnitTextureAtlasSprite.INSTANCE; }
        public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
    }
}
