// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashMap;
import java.util.List;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.client.CellModels;
import org.gt6modern.neoforge.machine.CatalogFluidStorageBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class CellModelBindingTest {
    private static final ResourceLocation CELL = ResourceLocation.parse("gt6modern:machine/fluid_tank/32611");

    @Test void actualInventoryModelIsBoundAgainOnEveryResourceBake() {
        var key = ModelResourceLocation.inventory(CELL);
        var original = new EmptyModel();
        var first = new HashMap<ModelResourceLocation, BakedModel>();
        first.put(key, original);
        CellModels.install(first, ignored -> UnitTextureAtlasSprite.INSTANCE);
        assertNotSame(original, first.get(key), "Actual registered Cell inventory model must be replaced");
        var stack = new ItemStack(Gt6Items.catalogMachineBlockItems().get(CELL).get());
        var resolved = first.get(key).getOverrides().resolve(first.get(key), stack, null, null, 0);
        assertNotNull(resolved);
        assertFalse(resolved.getQuads(null, null, RandomSource.create(0)).isEmpty());
        var second = new HashMap<ModelResourceLocation, BakedModel>();
        second.put(key, original);
        CellModels.install(second, ignored -> UnitTextureAtlasSprite.INSTANCE);
        assertNotSame(first.get(key), second.get(key), "Resource reload must not reuse old atlas/model bindings");
    }

    @Test void placedModelReadsFreshBlockEntityStateThroughModelData() {
        installActualWaterAppearance();
        var state = Gt6Blocks.machineBlocks().get(CELL).get().defaultBlockState();
        var entity = new CatalogFluidStorageBlockEntity(BlockPos.ZERO, state);
        var world = (BlockAndTintGetter) java.lang.reflect.Proxy.newProxyInstance(
            BlockAndTintGetter.class.getClassLoader(), new Class<?>[]{BlockAndTintGetter.class},
            (proxy, method, arguments) -> switch (method.getName()) {
                case "getBlockEntity" -> entity;
                case "getBlockState" -> state;
                default -> throw new AssertionError("Unexpected client world access: " + method.getName());
            });
        var key = BlockModelShaper.stateToModelLocation(state);
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        models.put(key, new EmptyModel());
        CellModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        var model = models.get(key);
        var before = model.getModelData(world, BlockPos.ZERO, state, ModelData.EMPTY);
        assertEquals(0, fluidQuads(model, state, before));
        assertEquals(1000, entity.fluidHandler(Direction.UP).fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE));
        var full = model.getModelData(world, BlockPos.ZERO, state, ModelData.EMPTY);
        assertNotSame(before, full, "Actual placed fluid must be captured as a fresh immutable model state");
        assertEquals(12, fluidQuads(model, state, full), "Filled placed Cell must render the actual fluid layer");
        entity.fluidHandler(Direction.UP).drain(1000, IFluidHandler.FluidAction.EXECUTE);
        var after = model.getModelData(world, BlockPos.ZERO, state, ModelData.EMPTY);
        assertNotSame(full, after);
        assertEquals(0, fluidQuads(model, state, after), "Drained placed Cell must stop rendering fluid");
        assertEquals(12, fluidQuads(model, state, full), "Earlier render snapshot must remain immutable after drain");
    }

    private static long fluidQuads(BakedModel model, BlockState state, ModelData data) {
        return model.getQuads(state, null, RandomSource.create(0), data, null).stream()
            .filter(quad -> quad.getTintIndex() == 1).count();
    }

    private static void installActualWaterAppearance() {
        if (net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(Fluids.WATER)
                != net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.DEFAULT) return;
        net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event;
        try {
            var constructor = net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            event = constructor.newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Actual client extension event fixture could not be constructed", exception);
        }
        try {
            var registration = net.neoforged.neoforge.client.ClientNeoForgeMod.class.getDeclaredMethod(
                "onRegisterClientExtensions", event.getClass());
            registration.setAccessible(true);
            registration.invoke(null, event);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Actual NeoForge water appearance registration failed", exception);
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
