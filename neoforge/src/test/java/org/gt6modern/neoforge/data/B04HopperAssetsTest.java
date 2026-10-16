/*
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.neoforge.client.Gt6Client;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.core.machine.MaterialHopperVariant;

class B04HopperAssetsTest {

    private static final String ID_HOPPER = "gt6modern:machine/storage_item/8000190";
    private static final String ID_QUEUE = "gt6modern:machine/storage_item/8200191";

    @Test
    void testTextureDirectories() {
        List<MachineCatalogEntry> entries = MachineCatalog.loadDefault().entries();
        int matched = 0;
        for (MachineCatalogEntry entry : entries) {
            String id = entry.id().toString();
            String dir = MachineBlockAssetsProvider.hopperTextureDirectory(entry);
            var variant = org.gt6modern.core.machine.MaterialHopperVariant.forEntry(entry);
            if (variant.isPresent()) {
                assertEquals(variant.orElseThrow().queue() ? "automation/queuehopper" : "automation/hopper", dir);
                matched++;
            } else assertNull(dir);
        }
        assertEquals(120, matched);
    }

    @Test
    void testBlockstateJson() {
        assertBlockstate(ID_HOPPER, "storage_item/8000190");
        assertBlockstate(ID_QUEUE, "storage_item/8200191");
        for (var variant : org.gt6modern.core.machine.MaterialHopperVariant.all()) {
            assertBlockstate(variant.entry().id().toString(), variant.entry().id().path().substring("machine/".length()));
        }
    }

    private void assertBlockstate(String id, String modelPath) {
        ResourceLocation rl = ResourceLocation.parse(id);
        JsonObject json = MachineBlockAssetsProvider.hopperBlockstateJson(rl);

        JsonObject variants = json.getAsJsonObject("variants");
        assertEquals(6, variants.keySet().size());
        assertTrue(variants.has("facing=down"));
        assertTrue(variants.has("facing=up"));
        assertTrue(variants.has("facing=north"));
        assertTrue(variants.has("facing=south"));
        assertTrue(variants.has("facing=east"));
        assertTrue(variants.has("facing=west"));
        assertFalse(variants.has("machine_state"));

        for (String key : variants.keySet()) {
            JsonObject v = variants.getAsJsonObject(key);
            assertFalse(v.has("x"), "no x rotation: " + key);
            assertFalse(v.has("y"), "no y rotation: " + key);
            String model = v.get("model").getAsString();
            if ("facing=down".equals(key)) {
                assertEquals("gt6modern:block/machine/" + modelPath, model);
            } else {
                assertEquals("gt6modern:block/machine/" + modelPath + "_" + key.substring("facing=".length()), model);
            }
        }

        JsonObject idle = variants.getAsJsonObject("facing=north");
        assertNotNull(idle);
    }


    @Test
    void modelsPreserveSourceBoundsFacesAndTextures() {
        String[] directories = {"automation/hopper", "automation/queuehopper"};
        String[] facings = {"up", "down", "north", "south", "west", "east"};
        int[][] baseBounds = {
            {0, 10, 0, 16, 16, 16},
            {4, 4, 4, 12, 10, 12},
            {6, 0, 6, 10, 4, 10},
            {6, 4, 0, 10, 8, 4},
            {6, 4, 12, 10, 8, 16},
            {0, 4, 6, 4, 8, 10},
            {12, 4, 6, 16, 8, 10}
        };
        String[] suffixes = {"down", "up", "north", "south", "west", "east"};
        for (String directory : directories) {
            for (String facing : facings) {
                JsonObject root = MachineBlockAssetsProvider.hopperModelJson(directory, facing);
                assertEquals("minecraft:cutout_mipped", root.get("render_type").getAsString());
                JsonObject textures = root.getAsJsonObject("textures");
                JsonArray elements = root.getAsJsonArray("elements");
                assertEquals("up".equals(facing) ? 4 : 6, elements.size());
                int[][] bounds = "up".equals(facing)
                    ? new int[][] {baseBounds[0], baseBounds[1]}
                    : new int[][] {baseBounds[0], baseBounds[1], switch (facing) {
                case "down" -> baseBounds[2];
                case "north" -> baseBounds[3];
                case "south" -> baseBounds[4];
                case "west" -> baseBounds[5];
                case "east" -> baseBounds[6];
                default -> throw new IllegalArgumentException(facing);
            }};
                for (int part = 0; part < bounds.length; part++) {
                    int[] b = bounds[part];
                    for (int overlay = 0; overlay < 2; overlay++) {
                        JsonObject element = elements.get(part * 2 + overlay).getAsJsonObject();
                        JsonArray from = element.getAsJsonArray("from");
                        JsonArray to = element.getAsJsonArray("to");
                        for (int c = 0; c < 3; c++) {
                            assertEquals(b[c], from.get(c).getAsInt());
                            assertEquals(b[c + 3], to.get(c).getAsInt());
                        }
                        assertFalse(element.has("rotation"));
                        JsonObject faces = element.getAsJsonObject("faces");
                        int expectedCount = part == 1 ? 5 : 6;
                        assertEquals(expectedCount, faces.size());
                        for (int s = 0; s < 6; s++) {
                            String side = suffixes[s];
                            boolean skip = part == 1 && "up".equals(side);
                            if (skip) {
                                assertFalse(faces.has(side));
                                continue;
                            }
                            String suffix = "up".equals(side) ? "top" : "down".equals(side) ? "bottom" : "side";
                            String key = (overlay == 1 ? "overlay_" : "") + suffix;
                            JsonObject face = faces.getAsJsonObject(side);
                            assertEquals("#" + key, face.get("texture").getAsString());
                            if (overlay == 0) assertEquals(0, face.get("tintindex").getAsInt());
                            else assertFalse(face.has("tintindex"), "Source overlays are never tinted or fullbright");
                            String expectedTexture = "gt6modern:block/machine/" + directory + "/"
                                + (overlay == 1 ? "overlay" : "colored") + "/" + suffix;
                            assertEquals(expectedTexture, textures.get(key).getAsString());
                            boolean cullExpected = "down".equals(side) ? b[1] == 0
                                : "up".equals(side) ? b[4] == 16
                                : "north".equals(side) ? b[2] == 0
                                : "south".equals(side) ? b[5] == 16
                                : "west".equals(side) ? b[0] == 0
                                : b[3] == 16;
                            assertEquals(cullExpected, face.has("cullface"));
                            if (cullExpected) {
                                assertEquals(side, face.get("cullface").getAsString());
                            }
                        }
                    }
                }
                assertEquals("gt6modern:block/machine/" + directory + "/colored/side",
                    root.getAsJsonObject("textures").get("particle").getAsString());
            }
        }
    }
    @Test void all120PublishedResourcesUseSixIndependentModelsAndResolveTheirTextures() throws Exception {
        assertEquals(120, MaterialHopperVariant.all().size());
        for (var variant : MaterialHopperVariant.all()) {
            var id = ResourceLocation.parse(variant.entry().id().toString());
            assertEquals(MachineBlockAssetsProvider.hopperBlockstateJson(id), resourceJson("/assets/gt6modern/blockstates/" + id.getPath() + ".json"));
            assertEquals("gt6modern:block/" + id.getPath(), resourceJson("/assets/gt6modern/models/item/" + id.getPath() + ".json").get("parent").getAsString());
            for (Direction facing : Direction.values()) {
                String suffix = facing == Direction.DOWN ? "" : "_" + facing.getSerializedName();
                var model = resourceJson("/assets/gt6modern/models/block/" + id.getPath() + suffix + ".json");
                assertEquals(MachineBlockAssetsProvider.hopperModelJson(variant.queue() ? "automation/queuehopper" : "automation/hopper", facing.getSerializedName()), model);
                assertEquals(0, Gt6Blocks.machineBlocks().get(id).get().defaultBlockState().getLightEmission());
            }
        }
        int textures = 0;
        for (String family : List.of("hopper", "queuehopper")) for (String layer : List.of("colored", "overlay")) for (String face : List.of("top", "bottom", "side")) {
            String path = "/assets/gt6modern/textures/block/machine/automation/" + family + "/" + layer + "/" + face + ".png";
            try (var stream = getClass().getResourceAsStream(path)) {
                assertNotNull(stream, path); assertNotNull(javax.imageio.ImageIO.read(stream), path); textures++;
            }
        }
        assertEquals(12, textures);
    }
    private static JsonObject resourceJson(String path) throws Exception {
        try (var stream = B04HopperAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return com.google.gson.JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
    @Test
    void actualClientBakingEventLightsOnlyFourSourceMaterialsColoredQuadsInWorldAndInventory() {
        var models = models();
        var originals = new HashMap<>(models);
        var bus = BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        bus.post(new ModelEvent.ModifyBakingResult(models, ignored -> UnitTextureAtlasSprite.INSTANCE, null));
        Set<String> glowingMaterials = new HashSet<>();
        int glowingProducts = 0;
        for (var variant : MaterialHopperVariant.all()) {
            var id = ResourceLocation.parse(variant.entry().id().toString());
            var block = Gt6Blocks.machineBlocks().get(id).get();
            if (variant.glowing()) { glowingProducts++; glowingMaterials.add(variant.materialId().toString()); }
            for (var state : block.getStateDefinition().getPossibleStates()) {
                var key = BlockModelShaper.stateToModelLocation(state);
                assertWrapped(originals.get(key), models.get(key), variant.glowing(), key.toString());
                for (Direction side : Direction.values()) assertQuads(originals.get(key), models.get(key), state, side, variant.glowing());
                assertQuads(originals.get(key), models.get(key), state, null, variant.glowing());
            }
            var key = ModelResourceLocation.inventory(id);
            var model = models.get(key);
            assertWrapped(originals.get(key), model, variant.glowing(), key.toString());
            assertQuads(originals.get(key), model, null, null, variant.glowing());
            if (variant.glowing()) {
                for (var context : ItemDisplayContext.values()) {
                    assertSame(model, model.applyTransform(context, new PoseStack(), false), key.toString());
                    assertSame(model, model.applyTransform(context, new PoseStack(), true), key.toString());
                }
                assertEquals(List.of(model), model.getRenderPasses(new ItemStack(block), false));
                assertEquals(List.of(model), model.getRenderPasses(new ItemStack(block), true));
            }
        }
        assertEquals(8, glowingProducts);
        assertEquals(Set.of("gt6modern:draconium_awakened", "gt6modern:octine", "gt6modern:infinity", "gt6modern:lumium"), glowingMaterials);
        assertEquals(originals.keySet(), models.keySet());
    }

    @Test
    void resourceReloadInstallsFreshWrappersWithoutMutatingOriginalLayers() {
        var first = models();
        var second = models();
        var bus = BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        bus.post(new ModelEvent.ModifyBakingResult(first, ignored -> UnitTextureAtlasSprite.INSTANCE, null));
        bus.post(new ModelEvent.ModifyBakingResult(second, ignored -> UnitTextureAtlasSprite.INSTANCE, null));
        for (var variant : MaterialHopperVariant.all()) {
            if (!variant.glowing()) continue;
            var key = ModelResourceLocation.inventory(ResourceLocation.parse(variant.entry().id().toString()));
            var a = first.get(key).getQuads(null, null, RandomSource.create(0));
            var b = second.get(key).getQuads(null, null, RandomSource.create(0));
            assertNotSame(a.getFirst(), b.getFirst(), key.toString());
            assertSame(a.getFirst(), first.get(key).getQuads(null, null, RandomSource.create(0)).getFirst());
            for (int vertex = 0; vertex < 4; vertex++) {
                assertEquals(0, a.get(1).getVertices()[vertex * IQuadTransformer.STRIDE + IQuadTransformer.UV2]);
                assertEquals(0, b.get(1).getVertices()[vertex * IQuadTransformer.STRIDE + IQuadTransformer.UV2]);
            }
        }
    }

    private static void assertWrapped(BakedModel original, BakedModel actual, boolean glowing, String message) {
        assertNotNull(actual, message);
        if (glowing) assertNotSame(original, actual, message); else assertSame(original, actual, message);
    }

    private static void assertQuads(BakedModel original, BakedModel model, BlockState state, Direction side, boolean glowing) {
        var before = original.getQuads(state, side, RandomSource.create(0));
        assertTrue(model.useAmbientOcclusion(), "overlays retain ambient lighting");
        for (var actual : List.of(model.getQuads(state, side, RandomSource.create(0)),
                model.getQuads(state, side, RandomSource.create(0), ModelData.EMPTY, null))) {
            assertEquals(2, actual.size());
            assertSame(before.get(1), actual.get(1), "overlay must stay ambient-lit and unmodified");
            for (int index = 0; index < actual.size(); index++) {
                var source = before.get(index);
                var quad = actual.get(index);
                boolean lit = glowing && index == 0;
                assertSame(source.getSprite(), quad.getSprite());
                assertEquals(source.getTintIndex(), quad.getTintIndex());
                assertEquals(source.getDirection(), quad.getDirection());
                if (!lit) assertSame(source, quad); else { assertFalse(quad.isShade()); assertFalse(quad.hasAmbientOcclusion()); }
                for (int vertex = 0; vertex < 4; vertex++) {
                    int offset = vertex * IQuadTransformer.STRIDE;
                    assertEquals(lit ? 0x00f000f0 : 0, quad.getVertices()[offset + IQuadTransformer.UV2]);
                    assertEquals(0, source.getVertices()[offset + IQuadTransformer.UV2]);
                    for (int attribute : new int[]{IQuadTransformer.POSITION, IQuadTransformer.POSITION + 1, IQuadTransformer.POSITION + 2,
                            IQuadTransformer.COLOR, IQuadTransformer.UV0, IQuadTransformer.UV0 + 1, IQuadTransformer.NORMAL}) {
                        assertEquals(source.getVertices()[offset + attribute], quad.getVertices()[offset + attribute]);
                    }
                }
            }
        }
    }

    private static Map<ModelResourceLocation, BakedModel> models() {
        Map<ModelResourceLocation, BakedModel> result = new HashMap<>();
        for (var variant : MaterialHopperVariant.all()) {
            var id = ResourceLocation.parse(variant.entry().id().toString());
            for (var state : Gt6Blocks.machineBlocks().get(id).get().getStateDefinition().getPossibleStates()) {
                result.put(BlockModelShaper.stateToModelLocation(state), new OriginalModel());
            }
            result.put(ModelResourceLocation.inventory(id), new OriginalModel());
        }
        return result;
    }

    private static final class OriginalModel implements BakedModel {
        final List<BakedQuad> quads;
        OriginalModel() {
            var layers = new java.util.ArrayList<BakedQuad>();
            for (int tint : new int[]{0, -1}) {
                var builder = new QuadBakingVertexConsumer();
                builder.setSprite(UnitTextureAtlasSprite.INSTANCE);
                builder.setDirection(Direction.NORTH);
                builder.setTintIndex(tint);
                builder.setShade(true);
                builder.setHasAmbientOcclusion(true);
                for (int i = 0; i < 4; i++) builder.addVertex(i / 4F, i / 5F, 0.25F).setColor(11, 37, 219, 241)
                    .setUv(i / 4F, i / 5F).setLight(0).setNormal(0, 0, -1);
                layers.add(builder.bakeQuad());
            }
            quads = List.copyOf(layers);
        }
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) { return quads; }
        @Override public boolean useAmbientOcclusion() { return true; }
        @Override public boolean isGui3d() { return true; }
        @Override public boolean usesBlockLight() { return true; }
        @Override public boolean isCustomRenderer() { return false; }
        @Override public TextureAtlasSprite getParticleIcon() { return UnitTextureAtlasSprite.INSTANCE; }
        @Override public ItemTransforms getTransforms() { return ItemTransforms.NO_TRANSFORMS; }
        @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
        @Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) { return List.of(); }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
    }
}
