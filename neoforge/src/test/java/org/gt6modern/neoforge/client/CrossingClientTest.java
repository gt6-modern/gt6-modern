// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * The 39 tool crossings carry tintindex 0 on the eleven base-pass elements and none on the eleven
 * overlay elements, so the block and item tint sources must answer colour on 0 and -1 elsewhere.
 * Two rows are GLOWING in the pinned material data (1878 Fiery Steel, 1892 Octine) and light their
 * base pass the way legacy BlockTextureDefault.get(..., glowing) does; every other crossing and
 * every non-crossing machine keeps ambient light.
 */
class CrossingClientTest {
    private static final ResourceLocation FIERY = ResourceLocation.parse("gt6modern:machine/placeable/1878");
    private static final ResourceLocation OCTINE = ResourceLocation.parse("gt6modern:machine/placeable/1892");
    private static final ResourceLocation STONE = ResourceLocation.parse("gt6modern:machine/placeable/1850");
    private static final ResourceLocation QUARTZ = ResourceLocation.parse("gt6modern:machine/placeable/1868");
    private static final ResourceLocation NON_CROSSING = ResourceLocation.parse("gt6modern:machine/basic_processing/20001");

    @Test
    void registeredColorsTintOnlyTheBasePassOfEveryCrossingRow() throws Exception {
        var blocks = construct(BlockColors.class);
        var items = construct(ItemColors.class);
        var bus = BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        bus.post(new RegisterColorHandlersEvent.Block(blocks));
        bus.post(new RegisterColorHandlersEvent.Item(items, blocks));

        int checked = 0;
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!entry.legacyClass().equals("MultiTileEntityCrossing")) continue;
            MachineBlock block = block(entry);
            int expected = expectedTint(entry);
            var stack = new ItemStack(block);
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                assertEquals(expected, blocks.getColor(state, null, BlockPos.ZERO, 0), "block tint0 " + entry.id());
                assertEquals(-1, blocks.getColor(state, null, BlockPos.ZERO, 1), "block overlay " + entry.id());
                assertEquals(-1, blocks.getColor(state, null, BlockPos.ZERO, -1), "block untinted " + entry.id());
            }
            assertEquals(expected, items.getColor(stack, 0), "item tint0 " + entry.id());
            assertEquals(-1, items.getColor(stack, 1), "item overlay " + entry.id());
            checked++;
        }
        assertEquals(39, checked, "the thirty-nine tool crossings");

        // The empty-material row keeps a neutral white instead of a material lookup.
        assertEquals(0xFFFFFFFF, blocks.getColor(block(entry(QUARTZ)).defaultBlockState(), null, BlockPos.ZERO, 0));
        assertTrue(entry(QUARTZ).materialId() == null || entry(QUARTZ).materialId().isEmpty()
            || entry(QUARTZ).materialId().indexOf(':') <= 0, "1868 really carries no namespaced material");
    }

    @Test
    void removeTheTintMappingAndTheCrossingAssertionsFail() throws Exception {
        // Discrimination guard: a crossing block whose colour is not registered must answer -1,
        // so the assertion above cannot pass for an arbitrary block.
        var blocks = construct(BlockColors.class);
        var items = construct(ItemColors.class);
        var bus = BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        bus.post(new RegisterColorHandlersEvent.Block(blocks));
        bus.post(new RegisterColorHandlersEvent.Item(items, blocks));
        MachineBlock machine = block(entry(NON_CROSSING));
        assertEquals(-1, blocks.getColor(machine.defaultBlockState(), null, BlockPos.ZERO, 0),
            "an unregistered non-crossing machine gets no crossing tint");
        assertEquals(-1, items.getColor(new ItemStack(machine), 0),
            "an unregistered non-crossing machine gets no crossing item tint");
    }

    @Test
    void glowingCrossingsLightOnlyTheirBasePassAndOthersStayAmbient() {
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        for (ResourceLocation id : List.of(FIERY, OCTINE, STONE, QUARTZ)) {
            for (var state : Gt6Blocks.machineBlocks().get(id).get().getStateDefinition().getPossibleStates()) {
                models.put(BlockModelShaper.stateToModelLocation(state), new TwoLayerModel());
            }
            models.put(ModelResourceLocation.inventory(id), new TwoLayerModel());
        }
        var originals = new HashMap<>(models);
        var bus = BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        bus.post(new ModelEvent.ModifyBakingResult(models, ignored -> UnitTextureAtlasSprite.INSTANCE, null));

        assertGlowing(originals, models, FIERY);
        assertGlowing(originals, models, OCTINE);
        assertAmbientOnly(originals, models, STONE);
        assertAmbientOnly(originals, models, QUARTZ);
    }

    @Test
    void onlyTheTwoSourceGlowingCrossingsAreDetected() {
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (!entry.legacyClass().equals("MultiTileEntityCrossing")) continue;
            String material = entry.materialId();
            boolean expected = material != null && material.indexOf(':') > 0
                && RuleMaterialProfiles.require(MaterialId.parse(material)).hasProperty("GLOWING");
            assertEquals(expected, CrossingModels.glowing(entry), entry.id() + " GLOWING");
        }
        assertTrue(CrossingModels.glowing(entry(FIERY)));
        assertTrue(CrossingModels.glowing(entry(OCTINE)));
        assertFalse(CrossingModels.glowing(entry(STONE)));
        assertFalse(CrossingModels.glowing(entry(QUARTZ)), "no material id means no material query");
        assertFalse(CrossingModels.glowing(null));
    }

    private static void assertGlowing(Map<ModelResourceLocation, BakedModel> originals,
            Map<ModelResourceLocation, BakedModel> models, ResourceLocation id) {
        var key = ModelResourceLocation.inventory(id);
        assertNotSame(originals.get(key), models.get(key), "GLOWING crossing inventory model is wrapped: " + id);
        assertQuads(originals.get(key), models.get(key), true);
    }

    private static void assertAmbientOnly(Map<ModelResourceLocation, BakedModel> originals,
            Map<ModelResourceLocation, BakedModel> models, ResourceLocation id) {
        var key = ModelResourceLocation.inventory(id);
        assertSame(originals.get(key), models.get(key), "non-GLOWING crossing keeps its model: " + id);
        assertQuads(originals.get(key), models.get(key), false);
    }

    private static void assertQuads(BakedModel original, BakedModel model, boolean glowing) {
        for (var actual : List.of(model.getQuads(null, null, RandomSource.create(0)),
                model.getQuads(null, null, RandomSource.create(0), ModelData.EMPTY, (RenderType) null))) {
            assertEquals(2, actual.size(), "base plus overlay");
            var source = original.getQuads(null, null, RandomSource.create(0));
            assertSame(source.get(1), actual.get(1), "overlay keeps ambient light");
            assertEquals(0, uv2(actual.get(1), 0), "overlay is not fullbright");
            BakedQuad base = actual.get(0);
            assertEquals(0, base.getTintIndex(), "base pass is the tinted layer");
            if (glowing) {
                assertFalse(base.isShade());
                for (int vertex = 0; vertex < 4; vertex++) assertEquals(0x00f000f0, uv2(base, vertex));
            } else {
                assertSame(source.get(0), base, "ambient lighting keeps the original base quad");
            }
        }
    }

    private static int uv2(BakedQuad quad, int vertex) {
        return quad.getVertices()[vertex * IQuadTransformer.STRIDE + IQuadTransformer.UV2];
    }

    private static int expectedTint(MachineCatalogEntry entry) {
        String material = entry.materialId();
        if (material == null || material.indexOf(':') <= 0) return 0xFFFFFFFF;
        return CompleteMaterialAppearance.display(MaterialId.parse(material)).argb();
    }

    private static MachineBlock block(MachineCatalogEntry entry) {
        return (MachineBlock) Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse(entry.id().toString())).get();
    }

    private static MachineCatalogEntry entry(ResourceLocation id) {
        return MachineCatalog.loadDefault().get(
            org.gt6modern.core.registry.NamespacedId.parse(id.toString())).orElseThrow();
    }

    private static <T> T construct(Class<T> type) throws Exception {
        var constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    /** One tinted base quad plus one untinted overlay quad, both ambient-lit, like the real model. */
    private static final class TwoLayerModel implements BakedModel {
        private final List<BakedQuad> quads;
        TwoLayerModel() {
            var layers = new java.util.ArrayList<BakedQuad>();
            for (int tint : new int[]{0, -1}) {
                var builder = new QuadBakingVertexConsumer();
                builder.setSprite(UnitTextureAtlasSprite.INSTANCE);
                builder.setDirection(Direction.NORTH);
                builder.setTintIndex(tint);
                builder.setShade(true);
                builder.setHasAmbientOcclusion(true);
                for (int vertex = 0; vertex < 4; vertex++) {
                    builder.addVertex(vertex / 4F, vertex / 5F, 0.25F)
                        .setColor(11, 37, 219, 241).setUv(vertex / 4F, vertex / 5F)
                        .setLight(0).setNormal(0, 0, -1);
                }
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
        @Override public List<net.minecraft.client.renderer.RenderType> getRenderTypes(ItemStack stack, boolean fabulous) { return List.of(); }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
    }
}
