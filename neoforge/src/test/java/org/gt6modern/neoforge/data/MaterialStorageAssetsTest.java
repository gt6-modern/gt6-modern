// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.SoundType;
import org.gt6modern.core.machine.MaterialStorageVariant;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MaterialStorageAssetsTest {
    @Test void everyFrameHasActualCasingTextureBaseTintUntintedOverlayAndFourFacings() throws Exception {
        for (var variant : MaterialStorageVariant.all()) {
            var model = MachineBlockAssetsProvider.materialStorageModel(variant);
            var appearance = CompleteMaterialAppearance.require(variant.materialId());
            String base = MaterialFamilyTextures.blockLocation(
                appearance.textureSet(), "casingmachine");
            String overlay = MaterialFamilyTextures.blockLocation(
                appearance.textureSet(), "casingmachine_overlay");
            // Literal pinned rows: every casingmachine / casingmachine_overlay row of
            // material_family_map.tsv is an identity row, so a map row rewritten to another
            // *existing* artifact fails here instead of resolving quietly.
            assertEquals("gt6modern:block/material_family/casingmachine", base);
            assertEquals("gt6modern:block/material_family/casingmachine_overlay", overlay);
            assertEquals(base, model.getAsJsonObject("textures").get("base").getAsString());
            assertEquals(overlay, model.getAsJsonObject("textures").get("overlay").getAsString());
            assertFalse(model.toString().contains("oak_planks"));
            var original = variant.bookshelf() ? MachineBlockAssetsProvider.bookshelfModelJson("oak") : MachineBlockAssetsProvider.bottleCrateModel("oak");
            var elements = model.getAsJsonArray("elements"); assertEquals(variant.bookshelf() ? 12 : 18, elements.size());
            for (int index = 0; index < elements.size(); index++) {
                var element = elements.get(index).getAsJsonObject(); boolean overlayLayer = index % 2 == 1;
                var originalElement = original.getAsJsonArray("elements").get(index / 2).getAsJsonObject();
                assertEquals(originalElement.get("from"), element.get("from"));
                assertEquals(originalElement.get("to"), element.get("to"));
                for (var face : element.getAsJsonObject("faces").entrySet()) {
                    var value = face.getValue().getAsJsonObject();
                    assertEquals(overlayLayer ? "#overlay" : "#base", value.get("texture").getAsString());
                    if (overlayLayer) assertFalse(value.has("tintindex")); else assertEquals(0, value.get("tintindex").getAsInt());
                }
            }
            assertTextureCopied(base);
            assertTextureCopied(overlay);
            var id = ResourceLocation.parse(variant.entry().id().toString());
            var states = MachineBlockAssetsProvider.bookshelfBlockstateJson(id).getAsJsonObject("variants");
            assertEquals(Set.of("facing=north", "facing=east", "facing=south", "facing=west"), states.keySet());
            assertEquals(model, json("/assets/gt6modern/models/block/" + id.getPath() + ".json"));
            assertEquals(states, json("/assets/gt6modern/blockstates/" + id.getPath() + ".json").get("variants"));
        }
    }
    @Test void allRegisteredMaterialProductsHaveSourcePhysicalPropertiesAndLegacyStackLimits() {
        for (var variant : MaterialStorageVariant.all()) {
            var entry = variant.entry(); var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            var state = block.defaultBlockState();
            assertEquals(SoundType.METAL, state.getSoundType());
            assertEquals(Float.parseFloat(entry.hardness()), state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
            assertEquals(Float.parseFloat(entry.resistance()), block.getExplosionResistance());
            assertTrue(state.requiresCorrectToolForDrops()); assertEquals(0, state.getLightEmission());
            for (Direction side : Direction.values()) {
                assertEquals(0, block.getFlammability(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side));
                assertEquals(0, block.getFireSpreadSpeed(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side));
            }
            assertEquals(variant.maxItemStack(), block.asItem().getDefaultInstance().getMaxStackSize());
        }
        for (var wood : org.gt6modern.core.machine.BookshelfVariant.values()) {
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(wood.id().toString())).get();
            assertEquals(SoundType.WOOD, block.defaultBlockState().getSoundType());
            assertEquals(2.0F, block.defaultBlockState().getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
            assertEquals(150, block.getFlammability(block.defaultBlockState(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP));
        }
        for (var wood : org.gt6modern.core.machine.BottleCrateState.WOODS) {
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(wood.machineId())).get();
            assertEquals(SoundType.WOOD, block.defaultBlockState().getSoundType());
            assertEquals(150, block.getFireSpreadSpeed(block.defaultBlockState(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.DOWN));
        }
    }
    /**
     * Both layers are resolved through the artifact map and checked at their own path. The
     * previous code rebuilt the overlay path as {@code texture + "_overlay"}, which re-derived
     * the naming convention the test was meant to verify.
     */
    private static void assertTextureCopied(String location) throws Exception {
        String resource = "/assets/gt6modern/textures/" + location.substring("gt6modern:".length()) + ".png";
        try (var stream = MaterialStorageAssetsTest.class.getResourceAsStream(resource)) {
            assertNotNull(stream, resource);
            assertNotNull(javax.imageio.ImageIO.read(stream), resource);
        }
    }
    private static JsonObject json(String path) throws Exception {
        try (var stream = MaterialStorageAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path); return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
