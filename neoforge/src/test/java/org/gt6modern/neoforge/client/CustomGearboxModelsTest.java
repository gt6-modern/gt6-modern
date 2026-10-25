// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashMap;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.junit.jupiter.api.Test;

class CustomGearboxModelsTest {
    @Test void everyConfigurationAndDirectionPreservesSourceLayersAndRotationSigns() {
        for (int configuration = 0; configuration < 256; configuration++) {
            for (int rotations = 0; rotations < 128; rotations++) for (Direction face : Direction.values()) {
                var layers = CustomGearboxModels.faceTextures(configuration, rotations, face);
                int axis = configuration / 64;
                boolean shaft = axis == 1 && (face == Direction.WEST || face == Direction.EAST)
                    || axis == 2 && (face == Direction.UP || face == Direction.DOWN)
                    || axis == 3 && (face == Direction.NORTH || face == Direction.SOUTH);
                assertEquals(shaft ? "gearbox_axle" : "gearbox", layers.getFirst());
                boolean gear = (configuration & (1 << face.get3DDataValue())) != 0;
                assertEquals(gear ? 2 : 1, layers.size());
                if (gear) assertEquals(rotations < 64 ? "gear"
                    : (rotations & (1 << face.get3DDataValue())) != 0 ? "gear_clockwise" : "gear_counterclockwise", layers.get(1));
            }
        }
    }

    @Test void outwardQuadsHaveMaterialColorNoTintAndConsistentNonMirroredUv() {
        for (Direction face : Direction.values()) for (boolean overlay : new boolean[]{false,true}) {
            var quad = CustomGearboxModels.quad(face, overlay, 0xffaabbcc, UnitTextureAtlasSprite.INSTANCE);
            assertEquals(face, FaceBakery.calculateFacing(quad.getVertices()));
            assertEquals(-1, quad.getTintIndex()); assertTrue(quad.isShade());
            int[] vertices = quad.getVertices();
            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * IQuadTransformer.STRIDE;
                assertEquals(0xffccbbaa, vertices[offset + IQuadTransformer.COLOR]);
                assertEquals(0, vertices[offset + IQuadTransformer.UV2]);
                assertEquals(vertex == 0 || vertex == 3 ? 0 : 1,
                    Float.intBitsToFloat(vertices[offset + IQuadTransformer.UV0]));
                assertEquals(vertex < 2 ? 1 : 0,
                    Float.intBitsToFloat(vertices[offset + IQuadTransformer.UV0 + 1]));
            }
        }
    }

    @Test void reloadOwnedWrappersUseWorldModelDataAndItemConfigurationWithoutEnergy() {
        var id = ResourceLocation.parse("gt6modern:machine/gear_box/24779");
        var key = new ModelResourceLocation(id, ""); var itemKey = ModelResourceLocation.inventory(id);
        var models = new HashMap<ModelResourceLocation,BakedModel>(); var original = new EmptyModel();
        models.put(key, original); models.put(itemKey, original);
        CustomGearboxModels.install(models, material -> UnitTextureAtlasSprite.INSTANCE);
        var world = models.get(key); var item = models.get(itemKey); assertNotSame(original, world);
        assertEquals(6, world.getQuads(null, null, RandomSource.create(0)).size());
        assertEquals(9, world.getQuads(null, null, RandomSource.create(0), CustomGearboxModels.data(7,64), null).size());
        assertTrue(world.getQuads(null, Direction.UP, RandomSource.create(0)).isEmpty());
        assertTrue(world.getQuads(null, Direction.UP, RandomSource.create(0), CustomGearboxModels.data(7,64), null).isEmpty());
        var stack = new ItemStack(Items.STONE); var root = new CompoundTag(); var tag = new CompoundTag();
        tag.putInt("Version",1); tag.putInt("Configuration",7); tag.putLong("Energy",999);
        root.put("CustomGearbox",tag); stack.set(DataComponents.CUSTOM_DATA,CustomData.of(root));
        var configured = item.getOverrides().resolve(item,stack,null,null,0);
        assertEquals(9, configured.getQuads(null,null,RandomSource.create(0)).size());
        assertEquals(1, configured.getRenderPasses(stack,false).size());
        assertEquals(1, configured.getRenderTypes(stack,false).size());
        assertNotNull(configured.getParticleIcon());
        assertNotNull(configured.getParticleIcon(CustomGearboxModels.data(7,0)));
        tag.putInt("Version",2); root.put("CustomGearbox",tag); stack.set(DataComponents.CUSTOM_DATA,CustomData.of(root));
        assertSame(item,item.getOverrides().resolve(item,stack,null,null,0));
        var fresh = new HashMap<ModelResourceLocation,BakedModel>(); fresh.put(key,original);
        CustomGearboxModels.install(fresh,material -> UnitTextureAtlasSprite.INSTANCE);
        assertNotSame(world,fresh.get(key),"resource reload must not retain an old wrapper/sprite provider");
    }

    @Test void worldAdapterReadsRealHostAndMatchesPersistedItemMesh() {
        var id = ResourceLocation.parse("gt6modern:machine/gear_box/24809");
        var block = org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(id).get();
        var host = new org.gt6modern.neoforge.machine.CustomGearboxBlockEntity(
            net.minecraft.core.BlockPos.ZERO, block.defaultBlockState());
        var stack = new ItemStack(block); var root = new CompoundTag(); var tag = new CompoundTag();
        tag.putInt("Version",1); tag.putInt("Configuration",64 | 3);
        root.put("CustomGearbox",tag); stack.set(DataComponents.CUSTOM_DATA,CustomData.of(root));
        host.readItem(stack);
        var world = (net.minecraft.world.level.BlockAndTintGetter) java.lang.reflect.Proxy.newProxyInstance(
            getClass().getClassLoader(),new Class<?>[]{net.minecraft.world.level.BlockAndTintGetter.class},
            (proxy,method,args) -> method.getName().equals("getBlockEntity") ? host : null);
        var key = new ModelResourceLocation(id, ""); var models = new HashMap<ModelResourceLocation,BakedModel>();
        models.put(key,new EmptyModel()); CustomGearboxModels.install(models,material -> UnitTextureAtlasSprite.INSTANCE);
        var model = models.get(key); var marker = new net.neoforged.neoforge.client.model.data.ModelProperty<Integer>();
        var input = net.neoforged.neoforge.client.model.data.ModelData.builder().with(marker,42).build();
        var data = model.getModelData(world,net.minecraft.core.BlockPos.ZERO,block.defaultBlockState(),input);
        assertEquals(42,data.get(marker));
        var actual = model.getQuads(block.defaultBlockState(),null,RandomSource.create(0),data,null);
        assertEquals(8,actual.size());
        assertEquals(1,model.getRenderTypes(block.defaultBlockState(),RandomSource.create(0),data).asList().size());
        for (var context : net.minecraft.world.item.ItemDisplayContext.values()) {
            assertSame(model,model.applyTransform(context,new com.mojang.blaze3d.vertex.PoseStack(),false));
            assertSame(model,model.applyTransform(context,new com.mojang.blaze3d.vertex.PoseStack(),true));
        }
        var emptyWorld = (net.minecraft.world.level.BlockAndTintGetter) java.lang.reflect.Proxy.newProxyInstance(
            getClass().getClassLoader(),new Class<?>[]{net.minecraft.world.level.BlockAndTintGetter.class},
            (proxy,method,args) -> null);
        var empty = model.getModelData(emptyWorld,net.minecraft.core.BlockPos.ZERO,block.defaultBlockState(),input);
        assertEquals(6,model.getQuads(block.defaultBlockState(),null,RandomSource.create(0),empty,null).size());
    }

    static final class EmptyModel implements BakedModel {
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) { return List.of(); }
        public boolean useAmbientOcclusion() { return true; }
        public boolean isGui3d() { return true; }
        public boolean usesBlockLight() { return true; }
        public boolean isCustomRenderer() { return false; }
        public TextureAtlasSprite getParticleIcon() { return UnitTextureAtlasSprite.INSTANCE; }
        public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
        public net.minecraft.client.renderer.block.model.ItemTransforms getTransforms() {
            return net.minecraft.client.renderer.block.model.ItemTransforms.NO_TRANSFORMS;
        }
    }
}
