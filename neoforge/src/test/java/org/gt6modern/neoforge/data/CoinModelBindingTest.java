// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.BlockAndTintGetter;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.client.CoinModels;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;
import org.gt6modern.neoforge.machine.ToolCoinBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CoinModelBindingTest {
    // Detects leaving the actual inventory model on its static machine parent,
    // stale component lookup, or accidentally wrapping the separate coin mold.
    @Test
    void actualInventoryOverrideAndRenderPassConsumeCurrentTypedState() {
        var coin = ModelResourceLocation.inventory(ResourceLocation.parse("gt6modern:machine/placeable/32700"));
        var mold = ModelResourceLocation.inventory(ResourceLocation.parse("gt6modern:machine/tool_machine/32701"));
        BakedModel parent = new EmptyModel();
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        models.put(coin, parent);
        models.put(mold, parent);
        CoinModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        var stack = new ItemStack(Items.GOLD_NUGGET);
        for (String material : List.of("copper", "gold")) {
            CoinItemStateAdapter.write(stack, new CoinItemState(1, MaterialId.gt6Modern(material), false,
                Collections.nCopies(16, 0), Collections.nCopies(16, 0)));
            var root = models.get(coin);
            var selected = root.getOverrides().resolve(root, stack, null, null, 0);
            var pass = selected.getRenderPasses(stack, false).getFirst();
            var faces = pass.getQuads(null, null, RandomSource.create(0), ModelData.EMPTY, null);
            assertFalse(faces.isEmpty(), "Actual coin override must supply relief geometry");
            assertEquals(material.equals("copper") ? 0xff5a82ff : 0xff50e6ff,
                faces.getFirst().getVertices()[IQuadTransformer.COLOR]);
        }
        assertSame(parent, models.get(mold), "Coinage mold is not a coin pile");
    }

    // Detects a static placed model or stale ModelData after the real update tag
    // replaces the material and occupied cell. The BE and packet payload are real;
    // the world lookup boundary merely supplies this BE without starting a level.
    @Test
    void placedModelDataReadsSynchronizedCoinStateAndCell() {
        var id = ResourceLocation.parse("gt6modern:machine/placeable/32700");
        var blockState = Gt6Blocks.machineBlocks().get(id).get().defaultBlockState();
        var client = new ToolCoinBlockEntity(BlockPos.ZERO, blockState);
        var world = (BlockAndTintGetter) java.lang.reflect.Proxy.newProxyInstance(
            BlockAndTintGetter.class.getClassLoader(), new Class<?>[]{BlockAndTintGetter.class},
            (proxy, method, arguments) -> {
                if (method.getName().equals("getBlockEntity")) return client;
                throw new UnsupportedOperationException(method.toString());
            });
        var key = new ModelResourceLocation(id, "");
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        models.put(key, new EmptyModel());
        CoinModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        for (int cell : new int[]{6, 9}) {
            var server = new ToolCoinBlockEntity(BlockPos.ZERO, blockState);
            server.initialize(new CoinItemState(1, MaterialId.gt6Modern(cell == 6 ? "copper" : "gold"), false,
                Collections.nCopies(16, 0), Collections.nCopies(16, 0)), cell);
            client.handleUpdateTag(server.getUpdateTag(RegistryAccess.EMPTY), RegistryAccess.EMPTY);
            var model = models.get(key);
            var data = model.getModelData(world, BlockPos.ZERO, blockState, ModelData.EMPTY);
            var faces = model.getQuads(blockState, null, RandomSource.create(0), data, null);
            assertFalse(faces.isEmpty(), "Placed coin model must consume actual BE ModelData");
            assertEquals(cell == 6 ? 0xff5a82ff : 0xff50e6ff,
                faces.getFirst().getVertices()[IQuadTransformer.COLOR]);
            float minimumX = Float.POSITIVE_INFINITY;
            for (var face : faces) for (int vertex = 0; vertex < 4; vertex++)
                minimumX = Math.min(minimumX, Float.intBitsToFloat(face.getVertices()[vertex * IQuadTransformer.STRIDE]));
            assertEquals(cell == 6 ? .25F : .5F, minimumX);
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
