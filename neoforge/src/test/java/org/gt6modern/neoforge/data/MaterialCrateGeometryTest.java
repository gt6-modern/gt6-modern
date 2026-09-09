// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonObject;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.neoforge.client.MaterialFormModelLoader;
import org.junit.jupiter.api.Test;

class MaterialCrateGeometryTest {
    @Test
    void crateInventoryIncludesUntintedWoodHousingUnderMaterialLayers() throws Exception {
        var form = CompleteContentCatalog.loadDefault().form("crate_gt_raw").orElseThrow();
        var factory = MaterialFormModelLoader.class.getDeclaredMethod("cube", FormCatalogEntry.class);
        factory.setAccessible(true);
        var elements = ((JsonObject) factory.invoke(null, form)).getAsJsonArray("elements");
        assertEquals(3, elements.size());
        assertEquals(-1, net.minecraft.util.GsonHelper.getAsInt(elements.get(0)
            .getAsJsonObject().getAsJsonObject("faces").getAsJsonObject("up"), "tintindex", -1));
        assertEquals("gt6modern:block/legacy/standalone/iconsets/crate",
            MaterialFormVisuals.textures(form, "SHINY", true).get("host").toString());
    }

    @Test
    void sourceMachineCasingsUseThreeDimensionalItemModels() {
        for (String path : new String[]{"casing_machine", "casing_machine_double", "casing_machine_quadruple", "casing_machine_dense"})
            assertTrue(MaterialFormVisuals.volume(CompleteContentCatalog.loadDefault().form(path).orElseThrow(), false), path);
    }

    // Source UseOverlayIcon defaults false only in-world; inventory retains
    // the wood housing plus contents. This catches sharing the wrong quad set.
    @Test
    @SuppressWarnings("unchecked")
    void defaultPlacedCrateHidesContentsWithoutHidingInventoryContents() throws Exception {
        assertTrue(CompleteContentCatalog.loadDefault().supports(org.gt6modern.core.material.MaterialId.gt6Modern("aluminium"),
            "crate_gt_ingot"), "valid aluminium crate fixture");
        try (var housing = new NamedSprite("gt6modern:block/legacy/standalone/iconsets/crate");
             var contents = new NamedSprite("gt6modern:block/material_family/copper/crategtingot");
             var overlay = new NamedSprite("gt6modern:block/material_family/copper/crategtingot_overlay")) {
            var faces = java.util.List.of(quad(housing, -1), quad(contents, 0), quad(overlay, -1));
            net.minecraft.client.resources.model.BakedModel template = new FixedModel(faces);
            var constructor = MaterialFormModelLoader.MaterialModel.class.getDeclaredConstructor(String.class, java.util.Map.class);
            constructor.setAccessible(true);
            var model = (net.minecraft.client.resources.model.BakedModel) constructor.newInstance("crate_gt_ingot",
                java.util.Map.of("NONE", template, "COPPER", template));
            var field = MaterialFormModelLoader.class.getDeclaredField("MATERIAL");
            field.setAccessible(true);
            var property = (net.neoforged.neoforge.client.model.data.ModelProperty<String>) field.get(null);
            var data = net.neoforged.neoforge.client.model.data.ModelData.builder().with(property, "gt6modern:aluminium").build();
            var state = org.gt6modern.neoforge.registration.Gt6Blocks.catalogFormBlocks()
                .get(net.minecraft.resources.ResourceLocation.parse("gt6modern:form_crate_gt_ingot")).get().defaultBlockState();
            var worldFaces = model.getQuads(state, null, net.minecraft.util.RandomSource.create(0), data, null);
            assertEquals(1, worldFaces.size());
            org.junit.jupiter.api.Assertions.assertSame(housing, worldFaces.getFirst().getSprite());
            var stack = new net.minecraft.world.item.ItemStack(state.getBlock());
            stack.set(org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:aluminium");
            var inventory = model.getOverrides().resolve(model, stack, null, null, 0);
            assertEquals(3, inventory.getQuads(null, null, net.minecraft.util.RandomSource.create(0),
                net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null).size());
        }
    }

    private static net.minecraft.client.renderer.block.model.BakedQuad quad(NamedSprite sprite, int tint) {
        int[] data = new int[net.neoforged.neoforge.client.model.IQuadTransformer.STRIDE * 4];
        return new net.minecraft.client.renderer.block.model.BakedQuad(data, tint, net.minecraft.core.Direction.UP, sprite, true);
    }

    private static final class NamedSprite extends net.minecraft.client.renderer.texture.TextureAtlasSprite implements AutoCloseable {
        NamedSprite(String name) {
            super(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS,
                new net.minecraft.client.renderer.texture.SpriteContents(net.minecraft.resources.ResourceLocation.parse(name),
                    new net.minecraft.client.resources.metadata.animation.FrameSize(1, 1),
                    new com.mojang.blaze3d.platform.NativeImage(1, 1, false),
                    net.minecraft.server.packs.resources.ResourceMetadata.EMPTY), 1, 1, 0, 0);
        }
        public void close() { contents().close(); }
    }

    private record FixedModel(java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> faces)
            implements net.minecraft.client.resources.model.BakedModel {
        public java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> getQuads(net.minecraft.world.level.block.state.BlockState state,
                net.minecraft.core.Direction side, net.minecraft.util.RandomSource random) { return faces; }
        public boolean useAmbientOcclusion() { return true; }
        public boolean isGui3d() { return true; }
        public boolean usesBlockLight() { return true; }
        public boolean isCustomRenderer() { return false; }
        public net.minecraft.client.renderer.texture.TextureAtlasSprite getParticleIcon() { return faces.getFirst().getSprite(); }
        public net.minecraft.client.renderer.block.model.ItemOverrides getOverrides() { return net.minecraft.client.renderer.block.model.ItemOverrides.EMPTY; }
    }
}
