// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.machine.FilterModelData;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Actual registered blocks and client event; named atlas fixtures exercise the baked mesh headlessly. */
class FilterModelsTest {
    private static final List<Integer> FILTERS = List.of(30256, 30257, 30258, 30259);
    private static final String TEXTURE_ROOT = "gt6modern:block/machine/extenders/";
    private static final RandomSource RANDOM = RandomSource.create(0);

    @Test void all36PairsHaveTwoCorrectLayersOnEachPhysicalFaceInEveryRegisteredState() {
        try (var atlas = new NamedAtlas()) {
            var models = worldModels();
            FilterModels.install(models, atlas);
            assertEquals(0xfffaf0f0,
                CompleteMaterialAppearance.require(MaterialId.parse("gt6modern:steel_galvanized")).argb());
            int statesChecked = 0;
            for (int id : FILTERS) {
                var block = block(id);
                assertEquals(id, block.entry().legacyId());
                assertEquals("gt6modern:steel_galvanized", block.entry().materialId());
                assertEquals(Set.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST),
                    new HashSet<>(block.getStateDefinition().getProperty("facing").getPossibleValues()));
                for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                    statesChecked++;
                    assertNotEquals(Direction.Axis.Y, state.getValue(HorizontalDirectionalBlock.FACING).getAxis());
                    BakedModel model = models.get(BlockModelShaper.stateToModelLocation(state));
                    for (Direction front : Direction.values()) for (Direction second : Direction.values()) {
                        ModelData data = FilterModelData.data(front, second);
                        int incomingFaces = 0, outgoingFaces = 0, totalQuads = 0;
                        assertTrue(model.getQuads(state, null, RANDOM, data, RenderType.cutoutMipped()).isEmpty());
                        for (Direction side : Direction.values()) {
                            String role = side == front ? "in" : side == second ? "out" : "side";
                            List<BakedQuad> quads = model.getQuads(state, side, RANDOM, data, RenderType.cutoutMipped());
                            assertEquals(2, quads.size(), id + ": " + front + "/" + second + " on " + side);
                            totalQuads += quads.size();
                            for (int layer = 0; layer < 2; layer++) {
                                BakedQuad quad = quads.get(layer);
                                ResourceLocation texture = texture(id, (layer == 0 ? "colored/" : "overlay/") + role);
                                assertSame(atlas.sprites.get(texture), quad.getSprite(), "Wrong atlas sprite object");
                                assertEquals(texture, quad.getSprite().contents().name());
                                assertEquals(side, quad.getDirection());
                                assertEquals(side, FaceBakery.calculateFacing(quad.getVertices()), "Wrong outward winding");
                                assertEquals(-1, quad.getTintIndex(), "Precolored quads must not be tinted again");
                                assertTrue(quad.isShade());
                                assertTrue(quad.hasAmbientOcclusion());
                                assertCubeFace(quad, side, layer == 0 ? 0xfff0f0fa : 0xffffffff);
                            }
                            if (role.equals("in")) incomingFaces++;
                            if (role.equals("out")) outgoingFaces++;
                            assertTrue(model.getQuads(state, side, RANDOM, data, RenderType.translucent()).isEmpty());
                        }
                        assertEquals(12, totalQuads);
                        assertEquals(1, incomingFaces);
                        assertEquals(front == second ? 0 : 1, outgoingFaces, "Equal facings must retain in priority");
                        assertEquals(List.of(RenderType.cutoutMipped()), model.getRenderTypes(state, RANDOM, data).asList());
                    }
                }
            }
            assertEquals(32, statesChecked, "Four horizontal facings × two existing visual states × four Filters");
            assertEquals(12, atlas.sprites.size(), "Only the two existing six-sprite texture families are used");
            assertEquals(12, atlas.requests, "Atlas lookups must be shared by all block states and Filter IDs");
        }
    }

    @Test void exactRegisteredWorldEntriesAreWrappedWhileInventoryAndNearbyIdsStayOriginal() {
        var models = worldModels();
        var untouched = new HashMap<ModelResourceLocation, BakedModel>();
        for (int id : FILTERS) {
            var item = ModelResourceLocation.inventory(id(id));
            untouched.put(item, new OriginalModel());
            // Synthetic empty/vertical keys are not the registered horizontal block states.
            untouched.put(new ModelResourceLocation(id(id), ""), new OriginalModel());
            untouched.put(new ModelResourceLocation(id(id), "facing=up,machine_state=idle"), new OriginalModel());
        }
        for (int id : List.of(30000, 30001, 30255, 30500)) {
            for (var state : placeable(id).getStateDefinition().getPossibleStates())
                untouched.put(BlockModelShaper.stateToModelLocation(state), new OriginalModel());
        }
        untouched.put(new ModelResourceLocation(ResourceLocation.parse("other:machine/storage_item/30256"),
            "facing=north,machine_state=idle"), new OriginalModel());
        untouched.put(new ModelResourceLocation(ResourceLocation.parse("gt6modern:machine/tool_machine/30256"),
            "facing=north,machine_state=idle"), new OriginalModel());
        models.putAll(untouched);
        var originals = new HashMap<>(models);
        FilterModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        assertEquals(originals.keySet(), models.keySet(), "No invented model locations");
        for (var entry : originals.entrySet()) {
            if (untouched.containsKey(entry.getKey())) assertSame(entry.getValue(), models.get(entry.getKey()));
            else assertNotSame(entry.getValue(), models.get(entry.getKey()));
        }
    }

    @Test void missingSnapshotUsesOriginalAndNewSnapshotImmediatelyChangesWorldFaceSelection() {
        try (var atlas = new NamedAtlas()) {
            var models = worldModels();
            var state = block(30256).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST);
            var key = BlockModelShaper.stateToModelLocation(state);
            var original = (OriginalModel) models.get(key);
            FilterModels.install(models, atlas);
            var model = models.get(key);
            for (ModelData missing : List.of(ModelData.EMPTY,
                    ModelData.of(FilterModelData.FRONT, Direction.UP),
                    ModelData.of(FilterModelData.SECOND, Direction.DOWN))) {
                assertSame(original.quads, model.getQuads(state, Direction.UP, RANDOM, missing, null));
                assertEquals(List.of(RenderType.solid()), model.getRenderTypes(state, RANDOM, missing).asList());
            }
            var first = FilterModelData.data(Direction.UP, Direction.DOWN);
            var changed = FilterModelData.data(Direction.DOWN, Direction.WEST);
            assertEquals(texture(30256, "colored/in"), model.getQuads(state, Direction.UP, RANDOM, first, null)
                .getFirst().getSprite().contents().name());
            assertEquals(texture(30256, "colored/side"), model.getQuads(state, Direction.UP, RANDOM, changed, null)
                .getFirst().getSprite().contents().name());
            assertEquals(texture(30256, "colored/out"), model.getQuads(state, Direction.WEST, RANDOM, changed, null)
                .getFirst().getSprite().contents().name());
            assertEquals(Direction.UP, first.get(FilterModelData.FRONT), "Earlier snapshots must stay immutable");
            assertSame(original.quads, model.getQuads(null, Direction.UP, RANDOM, changed, null));
            assertSame(original.quads, model.getQuads(state, Direction.UP, RANDOM));
        }
    }

    @Test void cacheIsBoundedTo36PairsPerFamilyAndSharedAcrossEveryCompatibleState() {
        try (var atlas = new NamedAtlas()) {
            var models = worldModels();
            FilterModels.install(models, atlas);
            var byFamily = new HashMap<String, Map<String, List<BakedQuad>>>();
            for (int id : FILTERS) {
                var byPair = byFamily.computeIfAbsent(family(id), ignored -> new HashMap<>());
                for (var state : block(id).getStateDefinition().getPossibleStates()) {
                    var model = models.get(BlockModelShaper.stateToModelLocation(state));
                    for (Direction front : Direction.values()) for (Direction second : Direction.values()) {
                        var quads = model.getQuads(state, Direction.NORTH, RANDOM, FilterModelData.data(front, second), null);
                        String pair = front + "/" + second;
                        var previous = byPair.putIfAbsent(pair, quads);
                        if (previous != null) assertSame(previous, quads, "State or slot ID duplicated a family cache");
                    }
                }
            }
            assertEquals(2, byFamily.size());
            for (var byPair : byFamily.values()) {
                assertEquals(36, byPair.size());
                var distinctLists = new IdentityHashMap<List<BakedQuad>, Boolean>();
                byPair.values().forEach(value -> distinctLists.put(value, true));
                assertEquals(36, distinctLists.size());
            }
            assertEquals(12, atlas.requests);
        }
    }

    @Test void actualBlockEntityUpdateTagsReplaceTheFacingSnapshotUsedByWorldQuads() {
        try (var atlas = new NamedAtlas()) {
            var models = worldModels();
            FilterModels.install(models, atlas);
            for (int id : FILTERS) {
                var state = block(id).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST);
                var source = new MachineBlockEntity(BlockPos.ZERO, state);
                var client = new MachineBlockEntity(BlockPos.ZERO, state);
                assertNotNull(source.filter());
                assertNotNull(client.filter());
                var model = models.get(BlockModelShaper.stateToModelLocation(state));
                ModelData earlier = null;
                Direction earlierFront = null;
                for (Direction[] pair : List.of(new Direction[]{Direction.UP, Direction.WEST},
                        new Direction[]{Direction.DOWN, Direction.DOWN},
                        new Direction[]{Direction.NORTH, Direction.SOUTH})) {
                    source.filter().setFront(pair[0]);
                    source.filter().setSecond(pair[1]);
                    var update = new CompoundTag();
                    update.put("gt6modern_filter_runtime", source.filter().save(RegistryAccess.EMPTY));
                    client.handleUpdateTag(update, RegistryAccess.EMPTY);
                    var data = client.getModelData();
                    assertEquals(pair[0], data.get(FilterModelData.FRONT));
                    assertEquals(pair[1], data.get(FilterModelData.SECOND));
                    if (earlier != null) assertEquals(earlierFront, earlier.get(FilterModelData.FRONT));
                    for (Direction side : Direction.values()) {
                        String role = side == pair[0] ? "in" : side == pair[1] ? "out" : "side";
                        assertEquals(texture(id, "colored/" + role),
                            model.getQuads(state, side, RANDOM, data, null).getFirst().getSprite().contents().name());
                    }
                    earlier = data;
                    earlierFront = pair[0];
                }
            }
            var unrelated = new MachineBlockEntity(BlockPos.ZERO, placeable(30000).defaultBlockState());
            assertFalse(unrelated.getModelData().has(FilterModelData.FRONT));
            assertFalse(unrelated.getModelData().has(FilterModelData.SECOND));
        }
    }

    @Test void resourceReloadUsesFreshSpritesAndDoesNotRetainEarlierGeometry() {
        try (var firstAtlas = new NamedAtlas(); var secondAtlas = new NamedAtlas()) {
            var firstModels = worldModels();
            var secondModels = worldModels();
            FilterModels.install(firstModels, firstAtlas);
            FilterModels.install(secondModels, secondAtlas);
            for (int id : FILTERS) {
                var state = block(id).defaultBlockState();
                var key = BlockModelShaper.stateToModelLocation(state);
                var data = FilterModelData.data(Direction.UP, Direction.EAST);
                var old = firstModels.get(key).getQuads(state, Direction.UP, RANDOM, data, null);
                var fresh = secondModels.get(key).getQuads(state, Direction.UP, RANDOM, data, null);
                assertNotSame(old, fresh);
                assertNotSame(old.getFirst().getSprite(), fresh.getFirst().getSprite());
                assertSame(secondAtlas.sprites.get(texture(id, "colored/in")), fresh.getFirst().getSprite());
                assertSame(firstAtlas.sprites.get(texture(id, "colored/in")), old.getFirst().getSprite());
            }
        }
    }

    @Test void originalParticleRenderDefaultsAndInventoryTransformsArePreserved() {
        var models = worldModels();
        var originals = new HashMap<>(models);
        FilterModels.install(models, ignored -> UnitTextureAtlasSprite.INSTANCE);
        var data = FilterModelData.data(Direction.UP, Direction.DOWN);
        for (var entry : originals.entrySet()) {
            var original = entry.getValue();
            var model = models.get(entry.getKey());
            assertSame(original.getParticleIcon(), model.getParticleIcon());
            assertSame(original.getParticleIcon(data), model.getParticleIcon(data));
            assertEquals(original.useAmbientOcclusion(), model.useAmbientOcclusion());
            assertEquals(original.isGui3d(), model.isGui3d());
            assertEquals(original.usesBlockLight(), model.usesBlockLight());
            assertEquals(original.isCustomRenderer(), model.isCustomRenderer());
            assertSame(original.getTransforms(), model.getTransforms());
            assertSame(original.getOverrides(), model.getOverrides());
            assertSame(original, model.applyTransform(ItemDisplayContext.GUI, new PoseStack(), false));
            assertEquals(original.getRenderPasses(ItemStack.EMPTY, false), model.getRenderPasses(ItemStack.EMPTY, false));
            assertEquals(original.getRenderTypes(ItemStack.EMPTY, false), model.getRenderTypes(ItemStack.EMPTY, false));
        }
    }

    @Test void existingB10ModelsReferenceAllTwelvePackagedSpritesAndKeepTheirCubeCulling() throws Exception {
        var textures = new HashSet<String>();
        for (int id : FILTERS) {
            JsonObject model = json("/assets/gt6modern/models/block/machine/storage_item/" + id + ".json");
            assertEquals("minecraft:cutout_mipped", model.get("render_type").getAsString());
            assertEquals(2, model.getAsJsonArray("elements").size());
            for (var elementValue : model.getAsJsonArray("elements")) {
                var element = elementValue.getAsJsonObject();
                assertEquals("[0,0,0]", element.getAsJsonArray("from").toString());
                assertEquals("[16,16,16]", element.getAsJsonArray("to").toString());
                var faces = element.getAsJsonObject("faces");
                assertEquals(6, faces.size());
                for (Direction side : Direction.values())
                    assertEquals(side.getSerializedName(), faces.getAsJsonObject(side.getSerializedName()).get("cullface").getAsString());
            }
            for (String layer : List.of("colored", "overlay")) for (String role : List.of("in", "out", "side")) {
                String texture = texture(id, layer + "/" + role).toString();
                assertTrue(model.getAsJsonObject("textures").entrySet().stream()
                    .anyMatch(entry -> entry.getValue().getAsString().equals(texture)), texture);
                textures.add(texture);
            }
        }
        assertEquals(12, textures.size());
        for (String texture : textures) {
            String path = "/assets/gt6modern/textures/" + ResourceLocation.parse(texture).getPath() + ".png";
            try (var input = FilterModelsTest.class.getResourceAsStream(path)) {
                assertNotNull(input, "Atlas source not packaged: " + path);
                assertArrayEquals(new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10}, input.readNBytes(8), path);
            }
        }
    }

    @Test void actualClientBootstrapInstallsAllRegisteredFilterWorldVariants() {
        var bus = BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        var models = worldModels();
        for (int id : FILTERS) models.put(ModelResourceLocation.inventory(id(id)), new OriginalModel());
        var originals = new HashMap<>(models);
        bus.post(new ModelEvent.ModifyBakingResult(models, ignored -> UnitTextureAtlasSprite.INSTANCE, null));
        for (var entry : originals.entrySet()) {
            if (entry.getKey().variant().equals("inventory")) assertSame(entry.getValue(), models.get(entry.getKey()));
            else assertNotSame(entry.getValue(), models.get(entry.getKey()), "Client event missed " + entry.getKey());
        }
    }

    private static void assertCubeFace(BakedQuad quad, Direction side, int color) {
        int axis = side.getAxis() == Direction.Axis.X ? 0 : side.getAxis() == Direction.Axis.Y ? 1 : 2;
        float plane = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
        var corners = new HashSet<String>();
        for (int index = 0; index < 4; index++) {
            int start = index * IQuadTransformer.STRIDE;
            float[] xyz = new float[3];
            for (int coordinate = 0; coordinate < 3; coordinate++) {
                xyz[coordinate] = Float.intBitsToFloat(quad.getVertices()[start + IQuadTransformer.POSITION + coordinate]);
                assertTrue(xyz[coordinate] == 0 || xyz[coordinate] == 1, "Not a source 0–16 cube corner");
            }
            assertEquals(plane, xyz[axis]);
            corners.add(xyz[0] + "/" + xyz[1] + "/" + xyz[2]);
            assertEquals(color, quad.getVertices()[start + IQuadTransformer.COLOR]);
            assertEquals(0, quad.getVertices()[start + IQuadTransformer.UV2]);
            assertEquals(index < 2 ? 0F : 1F, Float.intBitsToFloat(quad.getVertices()[start + IQuadTransformer.UV0]));
            assertEquals(index == 0 || index == 3 ? 0F : 1F,
                Float.intBitsToFloat(quad.getVertices()[start + IQuadTransformer.UV0 + 1]));
            int normal = (side.getStepX() * 127 & 255) | (side.getStepY() * 127 & 255) << 8
                | (side.getStepZ() * 127 & 255) << 16;
            assertEquals(normal, quad.getVertices()[start + IQuadTransformer.NORMAL]);
        }
        assertEquals(4, corners.size());
    }

    private static HashMap<ModelResourceLocation, BakedModel> worldModels() {
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        for (int id : FILTERS) for (var state : block(id).getStateDefinition().getPossibleStates())
            models.put(BlockModelShaper.stateToModelLocation(state), new OriginalModel());
        return models;
    }
    private static MachineBlock block(int id) {
        return registeredBlock(id(id));
    }
    private static MachineBlock placeable(int id) {
        return registeredBlock(ResourceLocation.parse("gt6modern:machine/placeable/" + id));
    }
    private static MachineBlock registeredBlock(ResourceLocation id) {
        var holder = Gt6Blocks.machineBlocks().get(id);
        assertNotNull(holder, "Actual catalog block absent: " + id);
        return assertInstanceOf(MachineBlock.class, holder.get());
    }
    private static ResourceLocation id(int id) { return ResourceLocation.parse("gt6modern:machine/storage_item/" + id); }
    private static String family(int id) { return id == 30259 ? "filter_prefix" : "filter_slots"; }
    private static ResourceLocation texture(int id, String suffix) {
        return ResourceLocation.parse(TEXTURE_ROOT + family(id) + "/" + suffix);
    }
    private static JsonObject json(String path) throws Exception {
        try (var stream = FilterModelsTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static final class NamedAtlas implements Function<Material, TextureAtlasSprite>, AutoCloseable {
        final Map<ResourceLocation, NamedSprite> sprites = new HashMap<>();
        int requests;
        @Override public TextureAtlasSprite apply(Material material) {
            assertEquals(TextureAtlas.LOCATION_BLOCKS, material.atlasLocation());
            requests++;
            return sprites.computeIfAbsent(material.texture(), NamedSprite::new);
        }
        @Override public void close() { sprites.values().forEach(sprite -> sprite.contents().close()); }
    }
    private static final class NamedSprite extends TextureAtlasSprite {
        NamedSprite(ResourceLocation name) {
            super(TextureAtlas.LOCATION_BLOCKS,
                new SpriteContents(name, new FrameSize(1, 1), new NativeImage(1, 1, false), ResourceMetadata.EMPTY),
                1, 1, 0, 0);
        }
    }
    private static final class OriginalModel implements BakedModel {
        final List<BakedQuad> quads = List.of(new BakedQuad(new int[4 * IQuadTransformer.STRIDE], -1,
            Direction.NORTH, UnitTextureAtlasSprite.INSTANCE, true));
        final ItemTransforms transforms = new ItemTransforms(ItemTransforms.NO_TRANSFORMS);
        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) { return quads; }
        @Override public boolean useAmbientOcclusion() { return false; }
        @Override public boolean isGui3d() { return false; }
        @Override public boolean usesBlockLight() { return false; }
        @Override public boolean isCustomRenderer() { return false; }
        @Override public TextureAtlasSprite getParticleIcon() { return UnitTextureAtlasSprite.INSTANCE; }
        @Override public ItemTransforms getTransforms() { return transforms; }
        @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
        @Override public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            return ChunkRenderTypeSet.of(RenderType.solid());
        }
        @Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) { return List.of(); }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
    }
}
