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
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;

class ToolMoldModelBindingTest {
    // Catches missing inventory/world replacement or accidentally wrapping another family.
    @Test void replacesBothModelsForAll78ActualIdentitiesAndLeavesCrucibleAlone() {
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        BakedModel original = new EmptyModel();
        var entries = MachineCatalog.loadDefault().entries().stream().filter(entry ->
            entry.legacyClass().equals("MultiTileEntityMold") || entry.legacyClass().equals("MultiTileEntityBasin")).toList();
        assertEquals(78, entries.size());
        for (var entry : entries) {
            var id = ResourceLocation.parse(entry.id().toString());
            models.put(new ModelResourceLocation(id, ""), original);
            models.put(ModelResourceLocation.inventory(id), original);
        }
        var crucible = ModelResourceLocation.inventory(ResourceLocation.parse("gt6modern:machine/tool_machine/1000"));
        models.put(crucible, original);
        ToolMoldModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        for (var entry : entries) {
            var id = ResourceLocation.parse(entry.id().toString());
            assertNotSame(original, models.get(new ModelResourceLocation(id, "")), "World mesh missing for " + id);
            assertNotSame(original, models.get(ModelResourceLocation.inventory(id)), "Inventory mesh missing for " + id);
        }
        assertSame(original, models.get(crucible));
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
