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
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.junit.jupiter.api.Test;

class ToolJuicerModelBindingTest {
    @Test void actualJuicerWorldAndItemUseDedicatedMeshWithoutReplacingOtherMachines() {
        var id = ResourceLocation.parse("gt6modern:machine/tool_machine/32722");
        var world = new ModelResourceLocation(id, "");
        var item = ModelResourceLocation.inventory(id);
        var other = ModelResourceLocation.inventory(ResourceLocation.parse("gt6modern:machine/tool_machine/32703"));
        BakedModel original = new EmptyModel();
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        models.put(world, original); models.put(item, original); models.put(other, original);
        ToolJuicerModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        assertNotSame(original, models.get(world));
        assertNotSame(original, models.get(item));
        assertEquals(38, models.get(item).getQuads(null, null, RandomSource.create(1)).size());
        assertSame(original, models.get(other));
    }

    @Test void actualClientBootstrapReceivesBakingEventAndInstallsJuicerModels() {
        var bus = BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        var id = ResourceLocation.parse("gt6modern:machine/tool_machine/32722");
        var world = new ModelResourceLocation(id, "");
        var item = ModelResourceLocation.inventory(id);
        var other = ModelResourceLocation.inventory(ResourceLocation.parse("gt6modern:machine/tool_machine/32703"));
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        BakedModel original = new EmptyModel();
        models.put(world, original); models.put(item, original); models.put(other, original);
        // This listener consumes only the event's baked map and sprite getter, never a bakery.
        bus.post(new ModelEvent.ModifyBakingResult(models, ignored -> UnitTextureAtlasSprite.INSTANCE, null));
        assertNotSame(original, models.get(world), "Actual client event subscription did not install the world Juicer renderer");
        assertEquals(38, models.get(world).getQuads(null, null, RandomSource.create(1)).size());
        assertNotSame(original, models.get(item), "Actual client event subscription did not install the inventory Juicer renderer");
        assertEquals(38, models.get(item).getQuads(null, null, RandomSource.create(1)).size());
        assertSame(original, models.get(other), "Unrelated tool machine model must stay original");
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
