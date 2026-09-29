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

    /**
     * Issue #313: the installer existed and its JUnit passed while
     * {@code Gt6Client} never wired it, so real clients shipped without the
     * mesh. This guard exercises the client's actual installer registry
     * instead of calling install directly: if the juicer binder ever
     * disappears from {@code Gt6Client.BAKED_MODEL_INSTALLERS}, this goes red
     * even though ToolJuicerModels itself is unchanged.
     */
    @Test void clientRegistryWiresAnInstallerCoveringTheJuicerMesh() {
        var id = ResourceLocation.parse("gt6modern:machine/tool_machine/32722");
        var world = new ModelResourceLocation(id, "");
        var item = ModelResourceLocation.inventory(id);
        BakedModel original = new EmptyModel();

        var wired = Gt6Client.BAKED_MODEL_INSTALLERS.stream()
            .filter(installer -> {
                var probe = new HashMap<ModelResourceLocation, BakedModel>();
                probe.put(world, original);
                probe.put(item, original);
                installer.install(probe, ignored -> UnitTextureAtlasSprite.INSTANCE);
                return probe.get(world) != original && probe.get(item) != original;
            })
            .findFirst()
            .orElseThrow(() -> new AssertionError(
                "Gt6Client.BAKED_MODEL_INSTALLERS must wire an installer covering "
                    + "machine/tool_machine/32722; the juicer mesh is dead without it (#313)"));

        var models = new HashMap<ModelResourceLocation, BakedModel>();
        models.put(item, original);
        wired.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        assertEquals(38, models.get(item).getQuads(null, null, RandomSource.create(1)).size());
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
