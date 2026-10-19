// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.gt6modern.core.machine.MaterialDrawerMassVariant;
import org.gt6modern.core.machine.MaterialHopperVariant;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * The fullbright quad wrapper used by the tool crossings was extracted out of
 * {@link MaterialLockerModels} instead of being copied, so the three furniture families that class
 * already served must keep behaving exactly as before. The regression compares the family loop
 * against the extracted entry point, key by key and quad by quad: changing either path, or letting
 * the extraction wrap a row the loop would leave alone, fails here.
 */
class MaterialLockerModelsExtractionTest {
    private static final List<MachineCatalogEntry> LOCKERS = MaterialChestLockerVariant.all().stream()
        .filter(variant -> variant.locker() && variant.glowing()).map(MaterialChestLockerVariant::entry).toList();
    private static final List<MachineCatalogEntry> HOPPERS = MaterialHopperVariant.all().stream()
        .filter(MaterialHopperVariant::glowing).map(MaterialHopperVariant::entry).toList();
    private static final List<MachineCatalogEntry> DRAWERS = MaterialDrawerMassVariant.all().stream()
        .filter(MaterialDrawerMassVariant::glowing).map(MaterialDrawerMassVariant::entry).toList();

    @Test
    void extractedEntryPointReproducesTheFamilyLoopForEveryGlowingRow() {
        assertTrue(LOCKERS.size() > 0 && HOPPERS.size() > 0 && DRAWERS.size() > 0,
            "all three furniture families still have glowing members");
        var loop = seeded();
        var extracted = seeded();

        MaterialLockerModels.install(loop, ignored -> UnitTextureAtlasSprite.INSTANCE);
        for (var entry : concat(LOCKERS, HOPPERS, DRAWERS)) wrapExtracted(extracted, entry);

        assertEquals(loop.keySet(), extracted.keySet(), "the entry point covers the same model locations");
        int wrapped = 0;
        for (var key : loop.keySet()) {
            BakedModel fromLoop = loop.get(key);
            BakedModel fromEntryPoint = extracted.get(key);
            boolean loopWrapped = !(fromLoop instanceof OriginalModel);
            boolean extractedWrapped = !(fromEntryPoint instanceof OriginalModel);
            assertEquals(loopWrapped, extractedWrapped, "same wrap decision for " + key);
            if (loopWrapped) {
                wrapped++;
                assertQuadsEqual(fromLoop, fromEntryPoint, "wrapped " + key);
                var quads = fromEntryPoint.getQuads(null, Direction.NORTH, RandomSource.create(0));
                assertLighting(quads.get(0), quads.get(1), true);
            } else {
                assertQuadsEqual(fromLoop, fromEntryPoint, "ambient " + key);
            }
        }
        assertTrue(wrapped > 0, "the extraction really wraps the glowing members");
    }

    @Test
    void extractedEntryPointWrapsEveryBlockStateAndTheInventoryModel() {
        var id = ResourceLocation.parse("gt6modern:machine/placeable/1878");
        var block = Gt6Blocks.machineBlocks().get(id).get();
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        for (var state : block.getStateDefinition().getPossibleStates()) {
            models.put(BlockModelShaper.stateToModelLocation(state), new OriginalModel());
        }
        models.put(ModelResourceLocation.inventory(id), new OriginalModel());
        var originals = new HashMap<>(models);

        MaterialLockerModels.installGlowingBlock(models, block, id);

        assertEquals(originals.keySet(), models.keySet(), "wrapping never adds or drops a model location");
        for (var key : originals.keySet()) {
            assertNotSame(originals.get(key), models.get(key), "wrapped: " + key);
            assertQuadsEqual(originals.get(key), models.get(key), "glowing " + key);
            var wrapped = models.get(key).getQuads(null, Direction.NORTH, RandomSource.create(0));
            assertLighting(wrapped.get(0), wrapped.get(1), true);
        }
        assertEquals(block.getStateDefinition().getPossibleStates().size() + 1, models.size(),
            "one wrap per block state plus the inventory model");
    }

    @Test
    void extractedEntryPointOnlyWrapsModelsPresentInTheMap() {
        // The family loop uses computeIfPresent, so a reload without the model must stay a no-op.
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        var id = ResourceLocation.parse("gt6modern:machine/placeable/1878");
        MaterialLockerModels.installGlowingBlock(models, Gt6Blocks.machineBlocks().get(id).get(), id);
        assertTrue(models.isEmpty(), "a model location that is not baked is never invented");
    }

    private static void assertQuadsEqual(BakedModel left, BakedModel right, String label) {
        for (Direction side : new Direction[]{null, Direction.NORTH, Direction.UP}) {
            var first = left.getQuads(null, side, RandomSource.create(0));
            var second = right.getQuads(null, side, RandomSource.create(0));
            assertEquals(first.size(), second.size(), "quad count for " + label + " side " + side);
            for (int index = 0; index < first.size(); index++) {
                BakedQuad a = first.get(index);
                BakedQuad b = second.get(index);
                assertEquals(a.getTintIndex(), b.getTintIndex(), label);
                assertEquals(a.getDirection(), b.getDirection(), label);
                assertSameGeometry(a, b, label);
            }
        }
    }

    /** Compare every vertex attribute except the packed light, which the wrapper deliberately rewrites. */
    private static void assertSameGeometry(BakedQuad a, BakedQuad b, String label) {
        int[] first = a.getVertices();
        int[] second = b.getVertices();
        assertEquals(first.length, second.length, "vertex stride for " + label);
        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * IQuadTransformer.STRIDE;
            for (int attribute = 0; attribute < IQuadTransformer.STRIDE; attribute++) {
                if (attribute == IQuadTransformer.UV2) continue;
                assertEquals(first[offset + attribute], second[offset + attribute],
                    "vertex " + vertex + " attribute " + attribute + " for " + label);
            }
        }
    }

    /** The wrapper lights tintindex-0 quads and leaves every untinted layer at the ambient light value. */
    private static void assertLighting(BakedQuad base, BakedQuad overlay, boolean baseLit) {
        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * IQuadTransformer.STRIDE + IQuadTransformer.UV2;
            assertEquals(baseLit ? 0x00f000f0 : 0, base.getVertices()[offset], "base pass lighting");
            assertEquals(0, overlay.getVertices()[offset], "overlay keeps ambient light");
        }
    }

    private static void wrapExtracted(Map<ModelResourceLocation, BakedModel> models, MachineCatalogEntry entry) {
        var id = ResourceLocation.parse(entry.id().toString());
        MaterialLockerModels.installGlowingBlock(models, Gt6Blocks.machineBlocks().get(id).get(), id);
    }

    private static List<MachineCatalogEntry> concat(List<MachineCatalogEntry> a, List<MachineCatalogEntry> b,
            List<MachineCatalogEntry> c) {
        var all = new ArrayList<MachineCatalogEntry>();
        all.addAll(a);
        all.addAll(b);
        all.addAll(c);
        return all;
    }

    private static Map<ModelResourceLocation, BakedModel> seeded() {
        var models = new HashMap<ModelResourceLocation, BakedModel>();
        for (var entry : concat(LOCKERS, HOPPERS, DRAWERS)) seedBlock(models, entry);
        return models;
    }

    private static void seedBlock(Map<ModelResourceLocation, BakedModel> models, MachineCatalogEntry entry) {
        var id = ResourceLocation.parse(entry.id().toString());
        var block = Gt6Blocks.machineBlocks().get(id).get();
        for (var state : block.getStateDefinition().getPossibleStates()) {
            models.put(BlockModelShaper.stateToModelLocation(state), new OriginalModel());
        }
        models.put(ModelResourceLocation.inventory(id), new OriginalModel());
    }

    private static final class OriginalModel implements BakedModel {
        private final List<BakedQuad> quads;
        OriginalModel() {
            var layers = new ArrayList<BakedQuad>();
            for (int tint : new int[]{0, -1}) {
                var builder = new QuadBakingVertexConsumer();
                builder.setSprite(UnitTextureAtlasSprite.INSTANCE);
                builder.setDirection(Direction.NORTH);
                builder.setTintIndex(tint);
                builder.setShade(true);
                builder.setHasAmbientOcclusion(true);
                for (int vertex = 0; vertex < 4; vertex++) {
                    builder.addVertex(vertex / 4F, vertex / 5F, 0.25F).setColor(11, 37, 219, 241)
                        .setUv(vertex / 4F, vertex / 5F).setLight(0).setNormal(0, 0, -1);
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
        @Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) { return List.of(); }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }
    }
}
