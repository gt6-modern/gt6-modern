// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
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
import net.minecraft.resources.ResourceLocation;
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
import org.gt6modern.core.machine.MaterialDrawerMassVariant;
import org.gt6modern.neoforge.client.Gt6Client;
import org.gt6modern.neoforge.machine.CatalogDrawerBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class DrawerMassAssetsTest {
    @Test
    void all120PublishedBlockAndItemModelsResolveToTheirSourceLayersAndFacingStates() throws Exception {
        var products = MaterialDrawerMassVariant.all();
        assertEquals(120, products.size());
        Set<String> ids = new HashSet<>();
        for (var variant : products) {
            var id = ResourceLocation.parse(variant.entry().id().toString());
            assertTrue(ids.add(id.toString()), id.toString());
            var model = json("/assets/gt6modern/models/block/" + id.getPath() + ".json");
            var state = json("/assets/gt6modern/blockstates/" + id.getPath() + ".json");
            assertEquals(variant.drawer() ? MachineBlockAssetsProvider.materialDrawerBlockstate(id)
                : MachineBlockAssetsProvider.bookshelfBlockstateJson(id), state, id.toString());
            if (variant.drawer()) assertEquals(MachineBlockAssetsProvider.materialDrawerModel(false), model, id.toString());
            assertSourceLayers(model, variant.drawer() ? "drawers/quad" : "massstorage/standard", false);
            assertEquals("gt6modern:block/" + id.getPath(),
                json("/assets/gt6modern/models/item/" + id.getPath() + ".json").get("parent").getAsString(), id.toString());
            var states = state.getAsJsonObject("variants");
            assertEquals(variant.drawer() ? Set.of("facing=north", "facing=south", "facing=west", "facing=east", "facing=up", "facing=down")
                : Set.of("facing=north", "facing=south", "facing=west", "facing=east"), states.keySet(), id.toString());
            var block = Gt6Blocks.machineBlocks().get(id).get();
            Set<Direction> facings = new HashSet<>();
            for (var blockState : block.getStateDefinition().getPossibleStates()) {
                Direction facing = blockState.getValue(variant.drawer() ? CatalogDrawerBlock.FACING : HorizontalDirectionalBlock.FACING);
                facings.add(facing);
                assertTrue(states.has("facing=" + facing.getSerializedName()), id + " " + blockState);
                assertEquals(0, blockState.getLightEmission(), "GLOWING is a colored-layer effect: " + id);
            }
            assertEquals(variant.drawer() ? Set.of(Direction.values())
                : Set.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST), facings, id.toString());
        }
        var vertical = json("/assets/gt6modern/models/block/machine/storage_item/drawer_vertical.json");
        assertEquals(MachineBlockAssetsProvider.materialDrawerModel(true), vertical);
        assertSourceLayers(vertical, "drawers/quad", true);
    }

    @Test
    void drawerFrontAndBackTakePrecedenceOverWorldTopAndBottomForAllSixFacings() throws Exception {
        var id = ResourceLocation.parse("gt6modern:machine/storage_item/4000185");
        var states = json("/assets/gt6modern/blockstates/" + id.getPath() + ".json").getAsJsonObject("variants");
        for (Direction facing : Direction.values()) {
            var state = states.getAsJsonObject("facing=" + facing.getSerializedName());
            var modelId = ResourceLocation.parse(state.get("model").getAsString());
            var model = json("/assets/" + modelId.getNamespace() + "/models/" + modelId.getPath() + ".json");
            for (int layer = 0; layer < 2; layer++) {
                var faces = model.getAsJsonArray("elements").get(layer).getAsJsonObject().getAsJsonObject("faces");
                for (Direction local : Direction.values()) {
                    Direction world = rotatedFace(local, state);
                    String texture = world == facing ? "front" : world == facing.getOpposite() ? "back"
                        : world == Direction.UP ? "top" : world == Direction.DOWN ? "bottom" : "side";
                    var face = faces.getAsJsonObject(local.getSerializedName());
                    assertEquals("#" + (layer == 0 ? "" : "overlay_") + texture, face.get("texture").getAsString(),
                        "facing=" + facing + " world=" + world + " layer=" + layer);
                    assertEquals(local.getSerializedName(), face.get("cullface").getAsString());
                }
            }
        }
    }

    @Test
    void allTwentySourceTexturesDecodeWithoutPlaceholderReferences() throws Exception {
        int count = 0;
        for (String family : List.of("drawers/quad", "massstorage/standard")) {
            for (String layer : List.of("colored", "overlay")) {
                for (String face : List.of("front", "back", "top", "bottom", "side")) {
                    String path = "/assets/gt6modern/textures/block/machine/" + family + "/" + layer + "/" + face + ".png";
                    try (var stream = getClass().getResourceAsStream(path)) {
                        assertNotNull(stream, path);
                        var image = javax.imageio.ImageIO.read(stream);
                        assertNotNull(image, path);
                        assertTrue(image.getWidth() > 0 && image.getHeight() > 0, path);
                        count++;
                    }
                }
            }
        }
        assertEquals(20, count);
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
        for (var variant : MaterialDrawerMassVariant.all()) {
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
        for (var variant : MaterialDrawerMassVariant.all()) {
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

    private static Direction rotatedFace(Direction direction, JsonObject state) {
        int x = state.has("x") ? state.get("x").getAsInt() : 0;
        int y = state.has("y") ? state.get("y").getAsInt() : 0;
        assertTrue(x == 0 || x == 180, "Drawer vertical model needs only an upside-down rotation");
        if (x == 180 && direction.getAxis() != Direction.Axis.X) direction = direction.getOpposite();
        for (int i = 0; i < y; i += 90) if (direction.getAxis().isHorizontal()) direction = direction.getClockWise();
        return direction;
    }

    private static void assertSourceLayers(JsonObject model, String family, boolean vertical) {
        assertEquals("minecraft:cutout_mipped", model.get("render_type").getAsString());
        var textures = model.getAsJsonObject("textures");
        String base = "gt6modern:block/machine/" + family + "/";
        assertEquals(11, textures.size());
        assertEquals(base + "colored/side", textures.get("particle").getAsString());
        for (String face : List.of("front", "back", "top", "bottom", "side")) {
            assertEquals(base + "colored/" + face, textures.get(face).getAsString());
            assertEquals(base + "overlay/" + face, textures.get("overlay_" + face).getAsString());
        }
        var elements = model.getAsJsonArray("elements");
        assertEquals(2, elements.size());
        for (int layer = 0; layer < 2; layer++) {
            var element = elements.get(layer).getAsJsonObject();
            for (int axis = 0; axis < 3; axis++) {
                assertEquals(0, element.getAsJsonArray("from").get(axis).getAsInt());
                assertEquals(16, element.getAsJsonArray("to").get(axis).getAsInt());
            }
            var faces = element.getAsJsonObject("faces");
            assertEquals(6, faces.size());
            for (Direction side : Direction.values()) {
                String texture = vertical ? (side == Direction.UP ? "front" : side == Direction.DOWN ? "back" : "side")
                    : switch (side) { case UP -> "top"; case DOWN -> "bottom"; case NORTH -> "front"; case SOUTH -> "back"; default -> "side"; };
                var face = faces.getAsJsonObject(side.getSerializedName());
                assertEquals("#" + (layer == 0 ? "" : "overlay_") + texture, face.get("texture").getAsString());
                if (layer == 0) assertEquals(0, face.get("tintindex").getAsInt()); else assertFalse(face.has("tintindex"));
                assertEquals(side.getSerializedName(), face.get("cullface").getAsString());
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
        for (var variant : MaterialDrawerMassVariant.all()) {
            var id = ResourceLocation.parse(variant.entry().id().toString());
            for (var state : Gt6Blocks.machineBlocks().get(id).get().getStateDefinition().getPossibleStates()) {
                result.put(BlockModelShaper.stateToModelLocation(state), new OriginalModel());
            }
            result.put(ModelResourceLocation.inventory(id), new OriginalModel());
        }
        return result;
    }

    private static JsonObject json(String path) throws Exception {
        try (var stream = DrawerMassAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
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
