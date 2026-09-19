// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.block.model.BakedQuad;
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
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.tool.MoldState;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class ToolMoldModelStateTest {
    // The actual item override/render pass must not stay on the uncarved static parent.
    @Test void portableConfigurationChangesActualInventoryRenderPass() {
        var root = model(true);
        var stack = new ItemStack(Items.BRICK);
        for (int shape : new int[]{1, 0x1ffffff}) {
            var configuration = new CompoundTag();
            configuration.putInt("Version", 1);
            configuration.putInt("Shape", shape);
            var custom = new CompoundTag();
            custom.put("ToolMold", configuration);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
            var selected = root.getOverrides().resolve(root, stack, null, null, 0);
            if (selected == null) selected = root;
            var pass = selected.getRenderPasses(stack, false).getFirst();
            assertEquals(shape == 1 ? 96 : 70,
                pass.getQuads(null, null, RandomSource.create(0), ModelData.EMPTY, null).stream()
                    .filter(q -> q.getVertices()[IQuadTransformer.COLOR] == 0xff4682dc).count());
        }
    }
    // The same world model must consume replacement snapshots instead of caching stale phase/shape.
    @Test void worldModelConsumesActualShapeAndThermalSnapshotsOnEveryReplacement() {
        var root = model(false);
        var steel = new MoltenMaterialState(MaterialId.gt6Modern("steel"), new MaterialAmount(72072000));
        for (boolean molten : new boolean[]{true, false}) {
            var snapshot = new MoldState.Snapshot(1, molten ? 2200 : 293,
                molten ? Optional.of(steel) : Optional.empty(), molten ? Optional.empty() : Optional.of(steel), false);
            var quads = root.getQuads(null, null, RandomSource.create(0), ToolMoldModels.data(1, snapshot), null);
            assertEquals(96, quads.stream().filter(q -> q.getVertices()[IQuadTransformer.COLOR] == 0xff4682dc).count());
            float expected = (molten ? 3 : 2) / 16F - .005F;
            assertTrue(quads.stream().anyMatch(q -> q.getDirection() == Direction.UP
                && Math.abs(Float.intBitsToFloat(q.getVertices()[1]) - expected) < .000001F));
        }
    }
    private static BakedModel model(boolean inventory) {
        var id = ResourceLocation.parse("gt6modern:machine/tool_machine/1055");
        var key = inventory ? ModelResourceLocation.inventory(id) : new ModelResourceLocation(id, "");
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        models.put(key, new EmptyModel());
        ToolMoldModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        return models.get(key);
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
