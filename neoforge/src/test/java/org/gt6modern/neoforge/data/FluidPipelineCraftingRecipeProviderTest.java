// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;

/**
 * Verifies the published fluid pipeline crafting recipes through the native
 * SourceCraftingRecipe serializer.
 */
class FluidPipelineCraftingRecipeProviderTest {
    private static final RegistryAccess REGISTRY_ACCESS =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer SERIALIZER =
        new SourceCraftingRecipe.Serializer();

    private static final String HASH = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String SEGMENT_PATH = "src/main/java/gregtech/loaders/a/Loader_Blocks.java";
    private static final String ENDPOINT_PATH = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";

    private static final List<String> SEGMENTS =
        List.of("stainless_steel", "tungsten", "adamantium", "draconium");

    private static final Map<String, Integer> SEGMENT_LEGACY_IDS = new LinkedHashMap<>();
    static {
        SEGMENT_LEGACY_IDS.put("stainless_steel", 26162);
        SEGMENT_LEGACY_IDS.put("tungsten", 26202);
        SEGMENT_LEGACY_IDS.put("adamantium", 26302);
        SEGMENT_LEGACY_IDS.put("draconium", 26382);
    }

    private static final Map<String, Integer> SEGMENT_LINES = new LinkedHashMap<>();
    static {
        SEGMENT_LINES.put("stainless_steel", 182);
        SEGMENT_LINES.put("tungsten", 183);
        SEGMENT_LINES.put("adamantium", 184);
        SEGMENT_LINES.put("draconium", 185);
    }

    private static SourceCraftingRecipe parse(JsonObject json) {
        return SERIALIZER.codec().codec()
            .parse(REGISTRY_ACCESS.createSerializationContext(JsonOps.INSTANCE), json)
            .getOrThrow();
    }

    private static JsonObject endpointJson() {
        return FluidPipelineCraftingRecipeProvider.recipes().get("endpoint_10061");
    }

    private static ItemStack realItem(String id) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        assertNotNull(item, "missing item " + id);
        assertFalse(item == net.minecraft.world.item.Items.AIR, "registered item is AIR: " + id);
        return new ItemStack(item);
    }

    private static List<ItemStack> plasticPlates() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        List<ItemStack> stacks = new ArrayList<>();
        for (RuleMaterialProfile profile : RuleMaterialProfiles.members("Plastic")) {
            MaterialId materialId = profile.materialId();
            if (catalog.supports(materialId, "plate")) {
                stacks.add(MaterialFormStacks.create(materialId, "plate", 1));
            }
        }
        assertFalse(stacks.isEmpty(), "ANY.Plastic plates must be available");
        return stacks;
    }

    private static List<ItemStack> wMediumPipes() {
        List<ItemStack> stacks = new ArrayList<>();
        for (RuleMaterialProfile profile : RuleMaterialProfiles.members("W")) {
            MaterialId materialId = profile.materialId();
            for (TransportCatalogEntry entry : mediumPipes()) {
                if (materialId.equals(entry.materialId())) {
                    Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(entry.id().toString()));
                    assertNotNull(item, "missing pipe item " + entry.id());
                    stacks.add(new ItemStack(item));
                }
            }
        }
        assertFalse(stacks.isEmpty(), "ANY.W medium pipes must be available");
        return stacks;
    }

    private static List<TransportCatalogEntry> mediumPipes() {
        List<TransportCatalogEntry> entries = new ArrayList<>();
        for (TransportCatalogEntry entry : CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE)) {
            if ("medium".equals(entry.variant())) {
                entries.add(entry);
            }
        }
        return entries;
    }

    private static List<ItemStack> wCasingStacks() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        List<ItemStack> stacks = new ArrayList<>();
        for (RuleMaterialProfile profile : RuleMaterialProfiles.members("W")) {
            MaterialId materialId = profile.materialId();
            if (catalog.supports(materialId, "casing_machine")) {
                stacks.add(MaterialFormStacks.create(materialId, "casing_machine", 1));
            }
        }
        assertFalse(stacks.isEmpty(), "ANY.W machine casings must be available");
        return stacks;
    }

    private static ItemStack wrench() {
        ItemStack wrench = realItem("gt6modern:standalone_tool_wrench");
        ToolItemStateAdapter.write(wrench, new org.gt6modern.core.machine.tool.ToolItemState(
            1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"), 100_000, 5_000, 0, 0, 0, "default"));
        return wrench;
    }

    private static CraftingInput input(ItemStack... slots) {
        return CraftingInput.of(3, 3, List.of(slots));
    }

    private static List<ItemStack> emptySlots() {
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            slots.add(ItemStack.EMPTY);
        }
        return slots;
    }

    @Test
    void recipesExposeFiveNamesAndPinnedSourceMetadata() {
        Map<String, JsonObject> recipes = FluidPipelineCraftingRecipeProvider.recipes();
        assertNotNull(recipes);
        assertEquals(5, recipes.size());

        for (String name : SEGMENTS) {
            JsonObject recipe = recipes.get(name);
            assertNotNull(recipe, "missing segment recipe " + name);
            JsonObject source = recipe.getAsJsonObject("source");
            JsonArray actualP = recipe.getAsJsonObject("key").getAsJsonObject("P").getAsJsonArray("ingredient");
            int expectedId = SEGMENT_LEGACY_IDS.get(name);
            String expectedPipe = "gt6modern:transport/fluid_pipe/" + expectedId;
            boolean foundNativeId = false;
            for (JsonElement e : actualP) {
                JsonObject ing = e.getAsJsonObject();
                if (ing.has("item") && expectedPipe.equals(ing.get("item").getAsString())) {
                    foundNativeId = true;
                    break;
                }
            }
            assertTrue(foundNativeId, "missing native pipe input " + expectedPipe + " for " + name);
            if (expectedId != 26202) {
                assertEquals(1, actualP.size(), "non-tungsten P must have exactly one input for " + name);
            }
            assertNotNull(source);
            assertEquals(SEGMENT_PATH, source.get("legacyPath").getAsString());
            assertEquals(HASH, source.get("sourceEntryKey").getAsString().contains(HASH) ? HASH : null);
            assertEquals("CR.shaped", source.get("legacySymbol").getAsString());
            assertEquals(SEGMENT_LINES.get(name).intValue(), source.get("legacyLines").getAsInt());
            assertEquals("gt6modern:long_distance_fluid_pipeline/" + name,
                recipe.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        }

        JsonObject endpoint = endpointJson();
        JsonObject source = endpoint.getAsJsonObject("source");
        assertNotNull(source);
        assertEquals(ENDPOINT_PATH, source.get("legacyPath").getAsString());
        assertEquals("aRegistry.add", source.get("legacySymbol").getAsString());
        assertEquals(907, source.get("legacyLines").getAsInt());
        assertEquals("gt6modern:machine/fluid_tank/10061",
            endpoint.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, endpoint.getAsJsonObject("result").get("count").getAsInt());
    }

    @Test
    void recipesRoundTripThroughNativeSerializerAndNetwork() {
        Map<String, JsonObject> recipes = FluidPipelineCraftingRecipeProvider.recipes();
        for (Map.Entry<String, JsonObject> entry : recipes.entrySet()) {
            SourceCraftingRecipe recipe = parse(entry.getValue());
            assertNotNull(recipe, "parsed recipe null for " + entry.getKey());
            assertNotNull(recipe.key());
            assertNotNull(recipe.source());
            assertEquals(4, recipe.source().size());
            assertNotNull(recipe.result());

            RegistryFriendlyByteBuf buffer =
                new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRY_ACCESS);
            try {
                SERIALIZER.streamCodec().encode(buffer, recipe);
                SourceCraftingRecipe copy = SERIALIZER.streamCodec().decode(buffer);
                assertEquals(recipe.source(), copy.source());
                assertEquals(recipe.result().getItem(), copy.result().getItem());
                assertEquals(recipe.result().getCount(), copy.result().getCount());
            } finally {
                buffer.release();
            }
        }
    }

    @Test
    void segmentRecipesCraftFromRealNativeIngredients() {
        Map<String, JsonObject> recipes = FluidPipelineCraftingRecipeProvider.recipes();
        List<ItemStack> plates = plasticPlates();
        ItemStack wrench = wrench();

        for (Map.Entry<String, Integer> segment : SEGMENT_LEGACY_IDS.entrySet()) {
            String name = segment.getKey();
            SourceCraftingRecipe recipe = parse(recipes.get(name));
            ItemStack pipe = realItem("gt6modern:transport/fluid_pipe/" + segment.getValue());
            Item expected = BuiltInRegistries.ITEM.get(
                ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/" + name));
            assertNotNull(expected);
            assertFalse(expected.equals(pipe.getItem()), "result must not equal storage pipe");

            List<ItemStack> slots = emptySlots();
            slots.set(0, plates.get(0));
            slots.set(1, pipe);
            slots.set(2, plates.get(0));
            slots.set(3, pipe);
            slots.set(4, wrench.copy());
            slots.set(5, pipe);
            slots.set(6, plates.get(0));
            slots.set(7, pipe);
            slots.set(8, plates.get(0));

            CraftingInput input = input(slots.toArray(new ItemStack[0]));
            assertTrue(recipe.matches(input, null), "segment recipe did not match: " + name);

            ItemStack result = recipe.assemble(input, REGISTRY_ACCESS);
            assertEquals(expected, result.getItem(), "wrong result item for " + name);
            assertEquals(1, result.getCount(), "wrong result count for " + name);
            assertNotNull(recipe.getRemainingItems(input));
        }
    }

    @Test
    void endpointRecipeCraftsFromRealNativeIngredients() {
        Map<String, JsonObject> recipes = FluidPipelineCraftingRecipeProvider.recipes();
        SourceCraftingRecipe recipe = parse(recipes.get("endpoint_10061"));

        ItemStack pipe = wMediumPipes().get(0);
        ItemStack casing = wCasingStacks().get(0);
        ItemStack plate = plasticPlates().get(0);

        List<ItemStack> slots = emptySlots();
        slots.set(0, plate);
        slots.set(1, pipe);
        slots.set(2, plate);
        slots.set(3, pipe);
        slots.set(4, casing);
        slots.set(5, pipe);
        slots.set(6, plate);
        slots.set(7, pipe);
        slots.set(8, plate);

        CraftingInput input = input(slots.toArray(new ItemStack[0]));
        assertTrue(recipe.matches(input, null), "endpoint recipe did not match");

        ItemStack result = recipe.assemble(input, REGISTRY_ACCESS);
        Item expected = BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/10061"));
        assertNotNull(expected);
        assertEquals(expected, result.getItem());
        assertEquals(1, result.getCount());

        for (ItemStack stack : recipe.getRemainingItems(input)) {
            assertTrue(stack.isEmpty(), "endpoint recipe must leave no remainder");
        }
    }

    @Test
    void everyNativePipeConsumesExactShapeAndPreservesWrench() {
        for (Map.Entry<String, Integer> entry : SEGMENT_LEGACY_IDS.entrySet()) {
            SourceCraftingRecipe recipe = parse(FluidPipelineCraftingRecipeProvider.recipes().get(entry.getKey()).getAsJsonObject());

            ItemStack pipe = realItem("gt6modern:transport/fluid_pipe/" + entry.getValue());
            ItemStack plate = plasticPlates().get(0);
            ItemStack wrench = wrench();
            wrench.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("pipeline wrench"));

            CraftingInput input = input(
                    plate.copy(), pipe.copy(), plate.copy(),
                    pipe.copy(), wrench, pipe.copy(),
                    plate.copy(), pipe.copy(), plate.copy());

            assertEquals(List.of("SPS", "PwP", "SPS"), recipe.pattern());
            assertTrue(recipe.matches(input, null));
            assertEquals(5000, ToolItemStateAdapter.read(input.getItem(4)).orElseThrow().damage());

            var remaining = recipe.getRemainingItems(input);
            ItemStack center = remaining.get(4);
            assertEquals(1, center.getCount());
            assertEquals(5800, ToolItemStateAdapter.read(center).orElseThrow().damage());
            assertEquals("pipeline wrench", center.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME).getString());

            for (int i = 0; i < 9; i++) {
                if (i != 4) {
                    assertTrue(remaining.get(i).isEmpty(), "slot " + i);
                }
            }

            int otherId = entry.getValue() == 26162 ? 26202 : 26162;
            CraftingInput swapped = input(
                    plate.copy(), realItem("gt6modern:transport/fluid_pipe/" + otherId), plate.copy(),
                    pipe.copy(), wrench, pipe.copy(),
                    plate.copy(), pipe.copy(), plate.copy());
            assertFalse(recipe.matches(swapped, null));

            CraftingInput stick = input(
                    plate.copy(), pipe.copy(), plate.copy(),
                    pipe.copy(), realItem("minecraft:stick"), pipe.copy(),
                    plate.copy(), pipe.copy(), plate.copy());
            assertFalse(recipe.matches(stick, null));
        }
    }

    @Test
    void groupsUseComponentPlatesAndAllRealWCasings() {
        SourceCraftingRecipe stainless = parse(
                FluidPipelineCraftingRecipeProvider.recipes().get("stainless_steel").getAsJsonObject());
        ItemStack pipe = realItem("gt6modern:transport/fluid_pipe/26162");
        ItemStack wrench = wrench();

        for (ItemStack plastic : plasticPlates()) {
            CraftingInput input = input(
                    plastic.copy(), pipe.copy(), plastic.copy(),
                    pipe.copy(), wrench, pipe.copy(),
                    plastic.copy(), pipe.copy(), plastic.copy());
            assertTrue(stainless.matches(input, null));
        }

        ItemStack noComponent = new ItemStack(realItem("gt6modern:form_plate").getItem());
        ItemStack validCorner = plasticPlates().get(0).copy();
        CraftingInput noComponentInput = input(
                noComponent, pipe.copy(), validCorner,
                pipe.copy(), wrench, pipe.copy(),
                validCorner.copy(), pipe.copy(), validCorner.copy());
        assertFalse(stainless.matches(noComponentInput, null));

        SourceCraftingRecipe endpoint = parse(
                FluidPipelineCraftingRecipeProvider.recipes().get("endpoint_10061").getAsJsonObject());
        ItemStack mediumPipe = wMediumPipes().get(0);
        ItemStack plate = plasticPlates().get(0);

        for (ItemStack casing : wCasingStacks()) {
            CraftingInput input = input(
                    plate.copy(), mediumPipe.copy(), plate.copy(),
                    mediumPipe.copy(), casing, mediumPipe.copy(),
                    plate.copy(), mediumPipe.copy(), plate.copy());

            assertTrue(endpoint.matches(input, null));

            ItemStack result = endpoint.assemble(input, REGISTRY_ACCESS);
            assertEquals("gt6modern:machine/fluid_tank/10061", BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
            assertEquals(1, result.getCount());

            for (ItemStack stack : endpoint.getRemainingItems(input)) {
                assertTrue(stack.isEmpty());
            }
        }
    }

}
