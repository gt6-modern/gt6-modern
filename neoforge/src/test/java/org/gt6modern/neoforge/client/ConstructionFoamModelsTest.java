// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.transport.ConstructionFoamState;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlock;
import org.junit.jupiter.api.Test;

class ConstructionFoamModelsTest {
    @Test void sourcePaletteAndFourTextures() {
        int[] colors = {0xff202020, 0xffff0000, 0xff00ff00, 0xff604000, 0xff0000ff, 0xff800080,
            0xff00ffff, 0xffc0c0c0, 0xff808080, 0xffffc0c0, 0xff80ff80, 0xffffff00,
            0xff8080ff, 0xffff00ff, 0xffff8000, 0xffffffff};
        var textures = new HashSet<>();
        for (boolean dry : new boolean[]{false, true}) for (boolean owned : new boolean[]{false, true}) {
            textures.add(ConstructionFoamModels.texture(dry, owned));
            for (int color = 0; color < 16; color++) {
                var foam = new ConstructionFoamState(true, dry, owned, color, null);
                assertEquals(colors[color], ConstructionFoamModels.tint(foam, ConstructionFoamModels.FOAM_TINT));
                assertEquals(-1, ConstructionFoamModels.tint(foam, 0));
            }
        }
        assertEquals(4, textures.size());
        assertEquals(-1, ConstructionFoamModels.tint(ConstructionFoamState.BARE, ConstructionFoamModels.FOAM_TINT));
        assertEquals(-1, ConstructionFoamModels.tint(null, ConstructionFoamModels.FOAM_TINT));
    }
    @Test void cubeFacesHaveOutwardWindingAndFullBounds() {
        for (Direction side : Direction.values()) {
            var quad = ConstructionFoamModels.quad(side, UnitTextureAtlasSprite.INSTANCE);
            assertEquals(side, FaceBakery.calculateFacing(quad.getVertices()));
            assertEquals(ConstructionFoamModels.FOAM_TINT, quad.getTintIndex());
            for (int vertex = 0; vertex < 4; vertex++) for (int axis = 0; axis < 3; axis++) {
                float coordinate = Float.intBitsToFloat(quad.getVertices()[vertex * IQuadTransformer.STRIDE + IQuadTransformer.POSITION + axis]);
                assertTrue(coordinate == 0 || coordinate == 1);
            }
        }
    }
    @Test void wetPreservesBareMeshDryReplacesItAndInventoryDoesNotDoubleDrawFaces() {
        var original = new BareModel();
        var shells = shells();
        var model = new ConstructionFoamModels.FoamModel(original, shells, null);
        var random = RandomSource.create(0);
        var block = Blocks.STONE.defaultBlockState();
        assertEquals(original.getQuads(block, null, random), model.getQuads(block, null, random));
        for (boolean dry : new boolean[]{false, true}) for (boolean owned : new boolean[]{false, true}) {
            var foam = new ConstructionFoamState(true, dry, owned, 1, null);
            var data = ModelData.builder().with(ConstructionFoamModels.FOAM, foam).build();
            var types = model.getRenderTypes(block, random, data);
            assertTrue(types.contains(RenderType.cutout()));
            assertEquals(!dry, types.contains(RenderType.solid()));
            for (Direction side : Direction.values()) {
                assertEquals(List.of(shells.get((dry ? 2 : 0) + (owned ? 1 : 0)).get(side.ordinal())),
                    model.getQuads(block, side, random, data, RenderType.cutout()));
            }
            assertEquals(dry ? 0 : 1, model.getQuads(block, null, random, data, RenderType.solid()).size());
            assertEquals(0, model.getQuads(block, null, random, data, RenderType.cutout()).size());
            var inventory = new ConstructionFoamModels.FoamModel(original, shells, foam);
            assertEquals(dry ? 6 : 7, inventory.getQuads(null, null, random).size());
            for (Direction side : Direction.values()) assertTrue(inventory.getQuads(null, side, random).isEmpty());
            assertSame(UnitTextureAtlasSprite.INSTANCE, model.getParticleIcon(data));
        }
    }
    @Test void actualClientBakingEventWrapsOnlySupportedFluidPipes() {
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        var original = new BareModel();
        Gt6Blocks.catalogTransportBlocks().forEach((id, holder) -> {
            models.put(ModelResourceLocation.inventory(id), original);
            models.put(BlockModelShaper.stateToModelLocation(holder.get().defaultBlockState()), original);
        });
        var bus = BusBuilder.builder().build(); Gt6Client.bootstrap(bus);
        bus.post(new ModelEvent.ModifyBakingResult(models, ignored -> UnitTextureAtlasSprite.INSTANCE, null));
        int[] count = {0};
        Gt6Blocks.catalogTransportBlocks().forEach((id, holder) -> {
            var block = (CatalogTransportBlock) holder.get();
            boolean wrapped = ConstructionFoamModels.supports(block);
            if (wrapped) count[0]++;
            assertEquals(wrapped, models.get(ModelResourceLocation.inventory(id)) != original);
            assertEquals(wrapped, models.get(BlockModelShaper.stateToModelLocation(block.defaultBlockState())) != original);
        });
        assertEquals(160, count[0]);
    }
    @Test void realColorEventsAndSerializedItemPassesMatchWorldSnapshot() throws Exception {
        var blockConstructor = net.minecraft.client.color.block.BlockColors.class.getDeclaredConstructor();
        blockConstructor.setAccessible(true); var blockColors = blockConstructor.newInstance();
        var itemConstructor = net.minecraft.client.color.item.ItemColors.class.getDeclaredConstructor();
        itemConstructor.setAccessible(true); var itemColors = itemConstructor.newInstance();
        var bus = BusBuilder.builder().build(); Gt6Client.bootstrap(bus);
        bus.post(new net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block(blockColors));
        bus.post(new net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item(itemColors, blockColors));
        var block = Gt6Blocks.catalogTransportBlocks().values().stream().map(holder -> (CatalogTransportBlock) holder.get())
            .filter(ConstructionFoamModels::supports).findFirst().orElseThrow();
        var host = new org.gt6modern.neoforge.transport.CatalogTransportBlockEntity(net.minecraft.core.BlockPos.ZERO, block.defaultBlockState());
        var world = (net.minecraft.world.level.BlockAndTintGetter) java.lang.reflect.Proxy.newProxyInstance(
            getClass().getClassLoader(), new Class<?>[]{net.minecraft.world.level.BlockAndTintGetter.class},
            (proxy, method, args) -> {
                if (method.getName().equals("getBlockEntity")) return host;
                throw new UnsupportedOperationException(method.getName());
            });
        var original = new BareModel();
        var model = new ConstructionFoamModels.FoamModel(original, shells(), null);
        for (boolean dry : new boolean[]{false, true}) for (boolean owned : new boolean[]{false, true}) for (int color = 0; color < 16; color++) {
            var foam = new ConstructionFoamState(true, dry, owned, color, null);
            host.foam().load(org.gt6modern.neoforge.transport.CatalogFluidPipeFoam.encode(foam, true));
            var stack = new net.minecraft.world.item.ItemStack(block);
            host.foam().writeItem(stack);
            int expected = ConstructionFoamModels.tint(foam, ConstructionFoamModels.FOAM_TINT);
            assertEquals(expected, blockColors.getColor(block.defaultBlockState(), world, net.minecraft.core.BlockPos.ZERO, ConstructionFoamModels.FOAM_TINT));
            assertEquals(expected, itemColors.getColor(stack, ConstructionFoamModels.FOAM_TINT));
            assertEquals(-1, itemColors.getColor(stack, 0));
            assertEquals(foam, model.getModelData(world, net.minecraft.core.BlockPos.ZERO, block.defaultBlockState(), ModelData.EMPTY).get(ConstructionFoamModels.FOAM));
            var pass = model.getRenderPasses(stack, false).getFirst();
            assertEquals(dry ? 6 : 7, pass.getQuads(null, null, RandomSource.create(0)).size());
            assertEquals(List.of(net.minecraft.client.renderer.Sheets.cutoutBlockSheet()), pass.getRenderTypes(stack, false));
            assertSame(pass, pass.applyTransform(net.minecraft.world.item.ItemDisplayContext.GUI, new com.mojang.blaze3d.vertex.PoseStack(), false));
        }
        var bare = new net.minecraft.world.item.ItemStack(block);
        assertEquals(original.getRenderPasses(bare, false), model.getRenderPasses(bare, false));
    }
    private static List<List<BakedQuad>> shells() {
        var result = new ArrayList<List<BakedQuad>>();
        for (int i = 0; i < 4; i++) result.add(java.util.Arrays.stream(Direction.values())
            .map(side -> ConstructionFoamModels.quad(side, UnitTextureAtlasSprite.INSTANCE)).toList());
        return result;
    }
    private static final class BareModel implements BakedModel {
        private final List<BakedQuad> quads = List.of(ConstructionFoamModels.quad(Direction.UP, UnitTextureAtlasSprite.INSTANCE));
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) { return side == null ? quads : List.of(); }
        @Override public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) { return ChunkRenderTypeSet.of(RenderType.solid()); }
        public boolean useAmbientOcclusion() { return true; }
        public boolean isGui3d() { return true; }
        public boolean usesBlockLight() { return true; }
        public boolean isCustomRenderer() { return false; }
        public TextureAtlasSprite getParticleIcon() { return UnitTextureAtlasSprite.INSTANCE; }
        public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
    }
}
