// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.client.MaterialFormModelLoader;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MaterialEmissionTest {
    // Detects ignoring source mCanGlow+GLOWING on the actual placed-model path,
    // or leaking light into the shared template/non-glowing aluminium material.
    @Test
    @SuppressWarnings("unchecked")
    void glowingSolidMaterialCarriesFullBrightVerticesButAluminiumAndTemplateDoNot() throws Exception {
        var base = quad(0);
        var overlay = quad(-1);
        BakedModel template = new FixedModel(List.of(base, overlay));
        var constructor = MaterialFormModelLoader.MaterialModel.class.getDeclaredConstructor(String.class, Map.class);
        constructor.setAccessible(true);
        String infinityFamily = CompleteMaterialAppearance.require(MaterialId.gt6Modern("infinity")).textureSet();
        String controlFamily = CompleteMaterialAppearance.require(MaterialId.gt6Modern("aluminium")).textureSet();
        var families = new java.util.HashMap<String, BakedModel>();
        families.put("NONE", template);
        families.put(infinityFamily, template);
        families.put(controlFamily, template);
        var model = (BakedModel) constructor.newInstance("block_solid", families);
        var field = MaterialFormModelLoader.class.getDeclaredField("MATERIAL");
        field.setAccessible(true);
        var property = (ModelProperty<String>) field.get(null);
        var state = Gt6Blocks.catalogFormBlocks().get(ResourceLocation.parse("gt6modern:form_block_solid")).get().defaultBlockState();
        for (String material : List.of("infinity", "aluminium")) {
            org.junit.jupiter.api.Assertions.assertTrue(org.gt6modern.core.content.CompleteContentCatalog.loadDefault()
                .supports(MaterialId.gt6Modern(material), "block_solid"), "valid fixture " + material);
            var data = ModelData.builder().with(property, "gt6modern:" + material).build();
            var result = model.getQuads(state, null, RandomSource.create(0), data, null);
            assertEquals(2, result.size());
            for (var face : result) {
                assertEquals(material.equals("aluminium"), face.isShade(), "constant source brightness");
                assertEquals(material.equals("aluminium"), face.hasAmbientOcclusion(), "source glow disables AO");
                for (int vertex = 0; vertex < 4; vertex++)
                assertEquals(material.equals("infinity") ? 0x00f000f0 : 0,
                    face.getVertices()[vertex * IQuadTransformer.STRIDE + IQuadTransformer.UV2], material);
            }
        }
        assertEquals(0, base.getVertices()[IQuadTransformer.UV2]);
        assertEquals(0, overlay.getVertices()[IQuadTransformer.UV2]);
    }

    private static BakedQuad quad(int tint) {
        int[] data = new int[IQuadTransformer.STRIDE * 4];
        for (int vertex = 0; vertex < 4; vertex++) data[vertex * IQuadTransformer.STRIDE + IQuadTransformer.COLOR] = -1;
        return new BakedQuad(data, tint, Direction.UP, UnitTextureAtlasSprite.INSTANCE, true);
    }

    private record FixedModel(List<BakedQuad> faces) implements BakedModel {
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) { return faces; }
        public boolean useAmbientOcclusion() { return true; }
        public boolean isGui3d() { return true; }
        public boolean usesBlockLight() { return true; }
        public boolean isCustomRenderer() { return false; }
        public TextureAtlasSprite getParticleIcon() { return UnitTextureAtlasSprite.INSTANCE; }
        public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
    }
}
