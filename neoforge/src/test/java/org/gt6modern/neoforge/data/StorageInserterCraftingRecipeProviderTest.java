// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Recipe semantics only: stateful tool fixtures do not prove B02 tool manufacturing. */
class StorageInserterCraftingRecipeProviderTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer SERIALIZER = new SourceCraftingRecipe.Serializer();
    private static final String PIPE = "gt6modern:transport/fluid_pipe/26145";
    private static final String RESULT = "gt6modern:machine/storage_item/32751";
    private static final String SOURCE_PATH = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final Map<String, String> SOURCE = Map.of(
        "sourceEntryKey", "source/" + SOURCE_PATH
            + "#L153#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1",
        "legacyPath", SOURCE_PATH,
        "legacyLines", "153",
        "legacySymbol", "aRegistry.add");

    // Independent pinned expectations: ANY.java:97-99 and MT.java:208-210,
    // 1358-1386,1571,1573. Vanilla targets: LoaderUnificationTargets.java:1291-1292.
    // No expectation is derived from RuleMaterialProfiles or the provider itself.
    private static final List<String> SAPPHIRE_GEMS = List.of(
        "sapphire", "ruby", "blue_sapphire", "green_sapphire", "purple_sapphire",
        "yellow_sapphire", "orange_sapphire");
    private static final List<String> DIAMOND_GEMS = List.of(
        "blue_diamond", "green_diamond", "purple_diamond", "red_diamond", "yellow_diamond",
        "pink_diamond", "diamond_industrial", "mana_diamond", "elven_dragonstone",
        "gravitite", "diamantine");
    private static final List<String> EMERALD_GEMS = List.of(
        "aquamarine", "morganite", "heliodor", "goshenite", "bixbite", "maxixe", "emeradic");

    @Test
    void publishesExactSourceShapeBindingsResultAndCompleteProvenance() {
        Map<String, JsonObject> recipes = StorageInserterCraftingRecipeProvider.recipes();
        assertEquals(Set.of("storage_inserter"), recipes.keySet());
        JsonObject json = recipes.get("storage_inserter");
        assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
        assertFalse(json.get("mirrored").getAsBoolean());
        assertEquals(List.of("PhP", "SDE", "PwP"), parse(json).pattern());
        assertEquals(Set.of("P", "S", "D", "E", "h", "w"), json.getAsJsonObject("key").keySet());
        assertEquals("craftingToolHardHammer", json.getAsJsonObject("key").getAsJsonObject("h")
            .get("tool").getAsString());
        assertEquals("craftingToolWrench", json.getAsJsonObject("key").getAsJsonObject("w")
            .get("tool").getAsString());
        assertEquals(Set.of("tool"), json.getAsJsonObject("key").getAsJsonObject("h").keySet());
        assertEquals(Set.of("tool"), json.getAsJsonObject("key").getAsJsonObject("w").keySet());
        assertEquals(RESULT, json.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, json.getAsJsonObject("result").get("count").getAsInt());
        assertEquals(SOURCE.keySet(), json.getAsJsonObject("source").keySet());
        SOURCE.forEach((field, expected) ->
            assertEquals(expected, json.getAsJsonObject("source").get(field).getAsString(), field));
        assertEquals(SOURCE, parse(json).source());
    }

    @Test
    void alternativesAreExactlyNativeSteelAndEverySupportedSourceGemMember() {
        JsonObject key = json().getAsJsonObject("key");
        assertEquals(Set.of("item:" + PIPE), ingredientIdentities(key, "P"));
        assertEquals(expectedGems(SAPPHIRE_GEMS, null), ingredientIdentities(key, "S"));
        assertEquals(expectedGems(DIAMOND_GEMS, "minecraft:diamond"), ingredientIdentities(key, "D"));
        assertEquals(expectedGems(EMERALD_GEMS, "minecraft:emerald"), ingredientIdentities(key, "E"));
    }

    @Test
    void eachOrdinaryGemAlternativeCraftsInItsOwnPositionOnly() {
        assertAllGemAlternatives(parse(json()));
    }

    @Test
    void rejectsWrongPipeMaterialSizeAndEveryMissingInput() {
        SourceCraftingRecipe recipe = parse(json());
        for (int slot : List.of(0, 2, 6, 8)) {
            for (String wrongPipe : List.of(
                    "gt6modern:transport/fluid_pipe/26165", // Stainless Steel is not ANY.Steel.
                    "gt6modern:transport/fluid_pipe/26205", // Tungsten quadruple.
                    "gt6modern:transport/fluid_pipe/26142", // Steel medium.
                    "gt6modern:transport/fluid_pipe/26146")) { // Steel nonuple.
                assertRejected(recipe, replace(slot, stack(wrongPipe)));
            }
        }
        for (int slot = 0; slot < 9; slot++) {
            assertRejected(recipe, replace(slot, ItemStack.EMPTY));
        }
    }

    @Test
    void rejectsOtherFormsUnboundMaterialsAndForgedCanonicalGems() {
        SourceCraftingRecipe recipe = parse(json());
        for (int slot : List.of(3, 4, 5)) {
            String material = switch (slot) {
                case 3 -> "sapphire";
                case 4 -> "diamond";
                default -> "emerald";
            };
            for (String form : List.of("dust", "gem_chipped", "gem_flawless", "plate_gem")) {
                assertRejected(recipe, replace(slot, MaterialFormStacks.create(
                    MaterialId.gt6Modern(material), form, 1)));
            }
            assertRejected(recipe, replace(slot, stack("gt6modern:form_gem")));
            assertRejected(recipe, replace(slot, stack("minecraft:quartz")));
            ItemStack unsupported = stack("gt6modern:form_gem");
            unsupported.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:not_a_material");
            assertRejected(recipe, replace(slot, unsupported));
        }
        for (String material : List.of("diamond", "emerald")) {
            ItemStack forged = stack("gt6modern:form_gem");
            forged.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:" + material);
            assertRejected(recipe, replace(material.equals("diamond") ? 4 : 5, forged));
        }
    }

    @Test
    void rejectsMirroredAndRepositionedPatternsAndSmallGrids() {
        SourceCraftingRecipe recipe = parse(json());
        List<ItemStack> mirrored = validSlots();
        ItemStack sapphire = mirrored.set(3, mirrored.get(5));
        mirrored.set(5, sapphire);
        assertRejected(recipe, input(mirrored));

        List<ItemStack> exchangedTools = validSlots();
        ItemStack hammer = exchangedTools.set(1, exchangedTools.get(7));
        exchangedTools.set(7, hammer);
        assertRejected(recipe, input(exchangedTools));
        List<ItemStack> exchangedCenter = validSlots();
        ItemStack diamond = exchangedCenter.set(4, exchangedCenter.get(3));
        exchangedCenter.set(3, diamond);
        assertRejected(recipe, input(exchangedCenter));

        assertTrue(recipe.canCraftInDimensions(3, 3));
        assertFalse(recipe.canCraftInDimensions(2, 3));
        assertFalse(recipe.canCraftInDimensions(3, 2));
        assertRejected(recipe, CraftingInput.of(2, 2, List.of(
            stack(PIPE), stack(PIPE), stack(PIPE), stack(PIPE))));
    }

    @Test
    void rejectsUninitializedWrongBrokenElectricAndWrongModeTools() {
        SourceCraftingRecipe recipe = parse(json());
        for (int slot : List.of(1, 7)) {
            String form = slot == 1 ? "hardhammer" : "wrench";
            String other = slot == 1 ? "wrench" : "hardhammer";
            assertRejected(recipe, replace(slot, stack("gt6modern:standalone_tool_" + form)));
            assertRejected(recipe, replace(slot, tool(other, state(5_000, 0, "default"))));
            assertRejected(recipe, replace(slot, tool("softhammer", state(5_000, 0, "default"))));
            assertRejected(recipe, replace(slot, tool(form, state(100_000, 0, "default"))));
            assertRejected(recipe, replace(slot, tool(form, state(5_000, 10_000, "default"))));
            assertRejected(recipe, replace(slot, tool(form, state(5_000, 0, other))));
            ItemStack disguised = stack("minecraft:stick");
            ToolItemStateAdapter.write(disguised, state(5_000, 0, form));
            assertRejected(recipe, replace(slot, disguised));
        }
    }

    @Test
    void supportsDefaultAndActualToolFormModes() {
        SourceCraftingRecipe recipe = parse(json());
        for (String hammerMode : List.of("default", "hardhammer")) {
            for (String wrenchMode : List.of("default", "wrench")) {
                List<ItemStack> slots = validSlots();
                slots.set(1, tool("hardhammer", state(5_000, 0, hammerMode)));
                slots.set(7, tool("wrench", state(5_000, 0, wrenchMode)));
                assertTrue(recipe.matches(input(slots), null));
            }
        }
    }

    @Test
    void assemblyAndToolRemaindersAreCopyOnlyWithExactFourHundredAndEightHundredWear() {
        SourceCraftingRecipe recipe = parse(json());
        List<ItemStack> slots = validSlots();
        slots.get(1).set(DataComponents.CUSTOM_NAME, Component.literal("Inserter hammer"));
        slots.get(7).set(DataComponents.CUSTOM_NAME, Component.literal("Inserter wrench"));
        CraftingInput input = input(slots);
        assertTrue(recipe.matches(input, null));
        ItemStack result = recipe.assemble(input, REGISTRIES);
        assertEquals(RESULT, BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
        assertEquals(1, result.getCount());
        result.shrink(1);
        assertEquals(1, recipe.assemble(input, REGISTRIES).getCount());
        assertEquals(1, recipe.getResultItem(REGISTRIES).getCount());

        var remaining = recipe.getRemainingItems(input);
        var repeated = recipe.getRemainingItems(input);
        assertEquals(9, remaining.size());
        for (int slot = 0; slot < 9; slot++) {
            if (slot == 1 || slot == 7) {
                long wear = slot == 1 ? 400 : 800;
                assertEquals(slots.get(slot).getItem(), remaining.get(slot).getItem());
                assertEquals(1, remaining.get(slot).getCount());
                assertEquals(state(5_000 + wear, 0, "default"),
                    ToolItemStateAdapter.read(remaining.get(slot)).orElseThrow());
                assertEquals(slots.get(slot).get(DataComponents.CUSTOM_NAME),
                    remaining.get(slot).get(DataComponents.CUSTOM_NAME));
                assertTrue(ItemStack.isSameItemSameComponents(remaining.get(slot), repeated.get(slot)));
                assertEquals(state(5_000, 0, "default"),
                    ToolItemStateAdapter.read(slots.get(slot)).orElseThrow());
            } else {
                assertTrue(remaining.get(slot).isEmpty(), "consumed material slot " + slot);
            }
            assertEquals(1, slots.get(slot).getCount(), "recipe inspection must not consume inputs");
        }
    }

    @Test
    void jsonAndNetworkRoundTripsPreserveAllAlternativesToolRolesAndProvenance() {
        SourceCraftingRecipe original = parse(json());
        JsonElement encoded = SERIALIZER.codec().codec().encodeStart(
            REGISTRIES.createSerializationContext(JsonOps.INSTANCE), original).getOrThrow();
        SourceCraftingRecipe jsonCopy = parse(encoded.getAsJsonObject());
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
        try {
            SERIALIZER.streamCodec().encode(buffer, jsonCopy);
            SourceCraftingRecipe networkCopy = SERIALIZER.streamCodec().decode(buffer);
            assertEquals(0, buffer.readableBytes());
            for (SourceCraftingRecipe recipe : List.of(jsonCopy, networkCopy)) {
                assertEquals(List.of("PhP", "SDE", "PwP"), recipe.pattern());
                assertFalse(recipe.mirrored());
                assertEquals(SOURCE, recipe.source());
                assertEquals(original.key().keySet(), recipe.key().keySet());
                assertEquals("craftingToolHardHammer", recipe.key().get("h").tool().orElseThrow());
                assertEquals("craftingToolWrench", recipe.key().get("w").tool().orElseThrow());
                assertEquals(RESULT, BuiltInRegistries.ITEM.getKey(recipe.result().getItem()).toString());
                assertEquals(1, recipe.result().getCount());
                assertAllGemAlternatives(recipe);
                assertRejected(recipe, replace(0, stack("gt6modern:transport/fluid_pipe/26165")));
                assertRejected(recipe, replace(1, stack("gt6modern:standalone_tool_hardhammer")));
                var remaining = recipe.getRemainingItems(input(validSlots()));
                assertEquals(5_400, ToolItemStateAdapter.read(remaining.get(1)).orElseThrow().damage());
                assertEquals(5_800, ToolItemStateAdapter.read(remaining.get(7)).orElseThrow().damage());
            }
        } finally {
            buffer.release();
        }
    }

    private static JsonObject json() {
        return StorageInserterCraftingRecipeProvider.recipes().get("storage_inserter");
    }

    private static SourceCraftingRecipe parse(JsonObject json) {
        return SERIALIZER.codec().codec().parse(
            REGISTRIES.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
    }

    private static Set<String> expectedGems(List<String> materials, String vanillaItem) {
        Set<String> expected = new HashSet<>();
        for (String material : materials) expected.add("gem:gt6modern:" + material);
        if (vanillaItem != null) expected.add("item:" + vanillaItem);
        return expected;
    }

    private static Set<String> ingredientIdentities(JsonObject key, String symbol) {
        JsonObject binding = key.getAsJsonObject(symbol);
        assertEquals(Set.of("ingredient"), binding.keySet());
        JsonArray alternatives = binding.getAsJsonArray("ingredient");
        Set<String> identities = new HashSet<>();
        for (JsonElement alternative : alternatives) {
            JsonObject value = alternative.getAsJsonObject();
            if (value.has("item")) {
                assertEquals(Set.of("item"), value.keySet());
                identities.add("item:" + value.get("item").getAsString());
            } else {
                assertEquals(Set.of("type", "items", "components"), value.keySet());
                assertEquals("neoforge:components", value.get("type").getAsString());
                assertEquals("gt6modern:form_gem", value.get("items").getAsString());
                JsonObject components = value.getAsJsonObject("components");
                assertEquals(Set.of("gt6modern:material_id"), components.keySet());
                identities.add("gem:" + components.get("gt6modern:material_id").getAsString());
            }
        }
        assertEquals(alternatives.size(), identities.size(), "duplicate ingredient alternative");
        return identities;
    }

    private static void assertAllGemAlternatives(SourceCraftingRecipe recipe) {
        for (int slot : List.of(3, 4, 5)) {
            List<String> materials = switch (slot) {
                case 3 -> SAPPHIRE_GEMS;
                case 4 -> DIAMOND_GEMS;
                default -> EMERALD_GEMS;
            };
            List<ItemStack> gems = new ArrayList<>();
            for (String material : materials) gems.add(gem(material));
            if (slot == 4) gems.add(stack("minecraft:diamond"));
            if (slot == 5) gems.add(stack("minecraft:emerald"));
            for (ItemStack gem : gems) {
                assertTrue(recipe.matches(replace(slot, gem), null), "expected gem " + gem);
                for (int wrongSlot : List.of(3, 4, 5)) {
                    if (wrongSlot != slot) assertRejected(recipe, replace(wrongSlot, gem));
                }
            }
        }
    }

    private static void assertRejected(SourceCraftingRecipe recipe, CraftingInput input) {
        assertFalse(recipe.matches(input, null));
        assertTrue(recipe.assemble(input, REGISTRIES).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
    }

    private static List<ItemStack> validSlots() {
        return new ArrayList<>(List.of(
            stack(PIPE), tool("hardhammer", state(5_000, 0, "default")), stack(PIPE),
            gem("sapphire"), stack("minecraft:diamond"), stack("minecraft:emerald"),
            stack(PIPE), tool("wrench", state(5_000, 0, "default")), stack(PIPE)));
    }

    private static CraftingInput replace(int slot, ItemStack replacement) {
        List<ItemStack> slots = validSlots();
        slots.set(slot, replacement);
        return input(slots);
    }

    private static CraftingInput input(List<ItemStack> slots) {
        return CraftingInput.of(3, 3, slots);
    }

    private static ItemStack stack(String id) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        assertFalse(item == Items.AIR, "unregistered fixture " + id);
        return new ItemStack(item);
    }

    private static ItemStack gem(String material) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), "gem", 1);
    }

    private static ItemStack tool(String form, ToolItemState state) {
        ItemStack tool = stack("gt6modern:standalone_tool_" + form);
        ToolItemStateAdapter.write(tool, state);
        return tool;
    }

    private static ToolItemState state(long damage, long electricCapacity, String mode) {
        return new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, damage, electricCapacity, electricCapacity, electricCapacity == 0 ? 0 : 32, mode);
    }
}
