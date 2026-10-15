// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.recipe.SourceShapelessRecipe;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Independent pinned source oracles; supplied tools do not prove B02 manufacture. */
class FilterBlockCraftingRecipeProviderTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer SHAPED = new SourceCraftingRecipe.Serializer();
    private static final SourceShapelessRecipe.Serializer SHAPELESS = new SourceShapelessRecipe.Serializer();
    private static final String MACHINES = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String COVERS = "src/main/java/gregtech/items/MultiItemTechnological.java";
    private static final String ITEM_PIPE = "gt6modern:transport/item_pipe/25102";
    private static final String FLUID_PIPE = "gt6modern:transport/fluid_pipe/26262";
    private record Expected(String result, List<String> pattern, String path, int line, String symbol) {}
    private static final Map<String, Expected> EXPECTED = expected();

    private static Map<String, Expected> expected() {
        Map<String, Expected> result = new LinkedHashMap<>();
        String[] names = {"items", "fluids", "items_fluids", "prefix"};
        String[][] patterns = {{" hY", "ZMZ", "Yw "}, {"Xh ", "ZMZ", " wX"}, {"XhY", "ZMF", "YwX"}, {"XZY", "hMw", "YZX"}};
        int[] lines = {1963, 1964, 1965, 1967};
        for (int i = 0; i < 4; i++) {
            result.put(names[i], new Expected(machine(30256 + i), List.of(patterns[i]), MACHINES, lines[i], "aRegistry.add"));
            result.put("reset_" + names[i], new Expected(machine(30256 + i), List.of(), MACHINES, lines[i], "CR.shapeless"));
        }
        result.put("blank_cover", new Expected(cover(1000), List.of("Sh", "Pd"), COVERS, 139, "CR.shaped"));
        result.put("item_filter_cover", new Expected(cover(1023), List.of(" Z ", "ZQZ", " Z "), COVERS, 162, "CR.shaped"));
        result.put("fluid_filter_cover", new Expected(cover(1024), List.of("Z Z", " Q ", "Z Z"), COVERS, 163, "CR.shaped"));
        result.put("reset_item_filter_cover", new Expected(cover(1023), List.of(), COVERS, 133, "CR.shapeless"));
        result.put("reset_fluid_filter_cover", new Expected(cover(1024), List.of(), COVERS, 134, "CR.shapeless"));
        result.put("electrum_medium_item_pipe", new Expected(ITEM_PIPE, List.of("PPP", "wzh"),
            "src/main/java/gregapi/tileentity/connectors/MultiTileEntityPipeItem.java", 77, "addItemPipes"));
        result.put("galvanized_medium_fluid_pipe", new Expected(FLUID_PIPE, List.of("PPP", "wzh"),
            "src/main/java/gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java", 94, "addFluidPipes"));
        return result;
    }

    @Test
    void exactlyFifteenRecipesKeepSourceShapesCanonicalResultsCountsAndProvenance() {
        Map<String, JsonObject> recipes = FilterBlockCraftingRecipeProvider.recipes();
        assertEquals(EXPECTED.keySet(), recipes.keySet());
        assertEquals(15, recipes.size());
        EXPECTED.forEach((name, expected) -> {
            JsonObject recipe = recipes.get(name);
            assertEquals(expected.result(), recipe.getAsJsonObject("result").get("id").getAsString(), name);
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt(), name);
            assertEquals(Set.of("id", "count"), recipe.getAsJsonObject("result").keySet());
            Map<String, String> provenance = provenance(expected);
            assertEquals(provenance.keySet(), recipe.getAsJsonObject("source").keySet());
            provenance.forEach((field, value) -> assertEquals(value, recipe.getAsJsonObject("source").get(field).getAsString(), name));
            if (expected.pattern().isEmpty()) {
                assertEquals("gt6modern:source_shapeless", recipe.get("type").getAsString());
                assertEquals(1, recipe.getAsJsonArray("ingredients").size());
                JsonObject binding = recipe.getAsJsonArray("ingredients").get(0).getAsJsonObject();
                if (name.equals("reset_item_filter_cover")) assertCover(binding, 1023);
                else if (name.equals("reset_fluid_filter_cover")) assertCover(binding, 1024);
                else assertItem(binding, expected.result());
                assertEquals(provenance, shapeless(recipe).source());
            } else {
                assertEquals("gt6modern:source_crafting", recipe.get("type").getAsString());
                assertFalse(recipe.get("mirrored").getAsBoolean());
                assertEquals(expected.pattern(), shaped(recipe).pattern());
                assertEquals(provenance, shaped(recipe).source());
            }
        });
    }

    @Test
    void exactMaterialBindingsUseActualGalvanizedRobustCasingsAndRealPipeItems() {
        for (String name : List.of("items", "fluids", "items_fluids", "prefix")) {
            JsonObject key = json(name).getAsJsonObject("key");
            assertMaterial(key.getAsJsonObject("M"), name.equals("items") || name.equals("fluids")
                ? "casing_machine" : "casing_machine_double", "steel_galvanized");
            if (!name.equals("fluids")) assertItem(key.getAsJsonObject("Y"), ITEM_PIPE);
            if (!name.equals("items")) assertItem(key.getAsJsonObject("X"), FLUID_PIPE);
            assertCover(key.getAsJsonObject("Z"), name.equals("fluids") ? 1024 : 1023);
            if (name.equals("items_fluids")) assertCover(key.getAsJsonObject("F"), 1024);
            assertTool(key.getAsJsonObject("h"), "craftingToolHardHammer");
            assertTool(key.getAsJsonObject("w"), "craftingToolWrench");
        }
        JsonObject blank = json("blank_cover").getAsJsonObject("key");
        assertMaterial(blank.getAsJsonObject("S"), "screw", "aluminium");
        assertMaterial(blank.getAsJsonObject("P"), "plate", "aluminium");
        assertTool(blank.getAsJsonObject("d"), "craftingToolScrewdriver");
        for (String name : List.of("item_filter_cover", "fluid_filter_cover")) {
            assertMaterial(json(name).getAsJsonObject("key").getAsJsonObject("Z"), "foil", "zinc");
            assertItem(json(name).getAsJsonObject("key").getAsJsonObject("Q"), cover(1000));
        }
        for (String name : List.of("electrum_medium_item_pipe", "galvanized_medium_fluid_pipe")) {
            JsonObject key = json(name).getAsJsonObject("key");
            assertMaterial(key.getAsJsonObject("P"), "plate_curved", name.startsWith("electrum") ? "electrum" : "steel_galvanized");
            assertTool(key.getAsJsonObject("z"), "craftingToolBendingCylinder");
        }
    }

    @Test
    void everySourceCraftConsumesOnlyMaterialsAndCopiesExactToolWear() {
        EXPECTED.forEach((name, expected) -> {
            if (expected.pattern().isEmpty()) return;
            SourceCraftingRecipe recipe = shaped(json(name));
            List<ItemStack> slots = grid(name);
            List<ItemStack> before = copies(slots);
            CraftingInput input = input(slots);
            assertTrue(recipe.matches(input, null), name);
            ItemStack output = recipe.assemble(input, REGISTRIES);
            assertEquals(expected.result(), id(output));
            assertEquals(1, output.getCount());
            output.shrink(1);
            assertEquals(1, recipe.assemble(input, REGISTRIES).getCount());
            var remainders = recipe.getRemainingItems(input);
            // CraftingInput.of crops a 3x3 physical blank-cover grid to 2x2.
            // Recipe remainders use that cropped input's indices, not physical slots.
            assertEquals(input.size(), remainders.size());
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack original = input.getItem(slot);
                var toolState = ToolItemStateAdapter.read(original);
                if (toolState.isPresent()) {
                    String path = BuiltInRegistries.ITEM.getKey(original.getItem()).getPath();
                    long wear = path.endsWith("wrench") ? 800 : path.endsWith("bending_cylinder") ? 100 : 400;
                    assertEquals(toolState.orElseThrow().use(wear, true).orElseThrow(), ToolItemStateAdapter.read(remainders.get(slot)).orElseThrow());
                    assertEquals(original.get(DataComponents.CUSTOM_NAME), remainders.get(slot).get(DataComponents.CUSTOM_NAME));
                    assertEquals(5_000, ToolItemStateAdapter.read(original).orElseThrow().damage());
                    assertEquals(1, remainders.get(slot).getCount());
                } else assertTrue(remainders.get(slot).isEmpty(), name + " material remainder at " + slot);
                assertEquals(original.isEmpty() ? 0 : 1, original.getCount());
            }
            for (int slot = 0; slot < slots.size(); slot++) {
                assertEquals(before.get(slot).getCount(), slots.get(slot).getCount(), "physical crafting input was consumed");
                assertTrue(ItemStack.isSameItemSameComponents(before.get(slot), slots.get(slot)), "physical crafting input changed");
            }
        });
    }

    @Test
    void rejectsMissingExtraMirroredMaterialAndUnusableToolInputs() {
        EXPECTED.forEach((name, expected) -> {
            if (expected.pattern().isEmpty()) return;
            SourceCraftingRecipe recipe = shaped(json(name));
            List<ItemStack> valid = grid(name);
            for (int slot = 0; slot < 9; slot++) {
                List<ItemStack> changed = copies(valid);
                changed.set(slot, valid.get(slot).isEmpty() ? new ItemStack(Items.STICK) : ItemStack.EMPTY);
                rejected(recipe, changed);
                if (ToolItemStateAdapter.read(valid.get(slot)).isPresent()) {
                    ItemStack absent = new ItemStack(valid.get(slot).getItem());
                    changed = copies(valid); changed.set(slot, absent); rejected(recipe, changed);
                    for (ToolItemState bad : List.of(state(100_000, 0, "default", "steel"),
                        state(5_000, 10_000, "default", "steel"), state(5_000, 0, "forged", "steel"),
                        state(5_000, 0, "default", "unknown_material"))) {
                        ItemStack tool = valid.get(slot).copy(); ToolItemStateAdapter.write(tool, bad);
                        changed = copies(valid); changed.set(slot, tool); rejected(recipe, changed);
                    }
                } else if (valid.get(slot).has(Gt6DataComponents.MATERIAL_ID.get())) {
                    ItemStack wrong = valid.get(slot).copy(); wrong.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:copper");
                    changed = copies(valid); changed.set(slot, wrong); rejected(recipe, changed);
                    wrong = new ItemStack(valid.get(slot).getItem());
                    changed = copies(valid); changed.set(slot, wrong); rejected(recipe, changed);
                }
            }
            if (!name.equals("item_filter_cover") && !name.equals("fluid_filter_cover")) {
                List<ItemStack> mirrored = copies(valid);
                int width = expected.pattern().getFirst().length();
                for (int y = 0; y < expected.pattern().size(); y++) for (int x = 0; x < width; x++) {
                    mirrored.set(y * 3 + x, valid.get(y * 3 + width - 1 - x));
                }
                rejected(recipe, mirrored);
            }
        });
    }

    @Test
    void filtersRejectGenericWrongMaterialAndWrongSizePipesAndWrongCasingThickness() {
        for (String name : List.of("items", "fluids", "items_fluids", "prefix")) {
            SourceCraftingRecipe recipe = shaped(json(name));
            List<ItemStack> valid = grid(name);
            for (int slot = 0; slot < 9; slot++) {
                String actual = id(valid.get(slot));
                if (actual.equals(ITEM_PIPE) || actual.equals(FLUID_PIPE)) {
                    for (ItemStack wrong : List.of(rawForm("pipe_medium", actual.equals(ITEM_PIPE) ? "electrum" : "steel_galvanized"),
                        stack("gt6modern:transport/item_pipe/25103"), stack("gt6modern:transport/item_pipe/25122"),
                        stack("gt6modern:transport/fluid_pipe/26261"), stack("gt6modern:transport/fluid_pipe/26142"))) {
                        List<ItemStack> changed = copies(valid); changed.set(slot, wrong); rejected(recipe, changed);
                    }
                }
            }
            List<ItemStack> changed = copies(valid);
            changed.set(4, form(name.equals("items") || name.equals("fluids") ? "casing_machine_double" : "casing_machine", "steel_galvanized"));
            rejected(recipe, changed);
        }
    }

    @Test
    void sixResetRecipesReturnFreshFixedOutputsAndNeverCopyConfigurationOrNames() {
        EXPECTED.forEach((name, expected) -> {
            if (!expected.pattern().isEmpty()) return;
            SourceShapelessRecipe recipe = shapeless(json(name));
            ItemStack configured = stack(expected.result());
            CompoundTag tag = new CompoundTag(); tag.putBoolean("inverted", true); tag.putString("filter", "configured");
            configured.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            configured.set(DataComponents.CUSTOM_NAME, Component.literal("Configured filter"));
            CraftingInput input = CraftingInput.of(1, 1, List.of(configured));
            assertTrue(recipe.matches(input, null));
            ItemStack result = recipe.assemble(input, REGISTRIES);
            assertEquals(expected.result(), id(result));
            assertEquals(1, result.getCount());
            assertFalse(result.has(DataComponents.CUSTOM_DATA));
            assertFalse(result.has(DataComponents.CUSTOM_NAME));
            assertTrue(recipe.getRemainingItems(input).getFirst().isEmpty());
            assertTrue(configured.has(DataComponents.CUSTOM_DATA));
            result.set(DataComponents.CUSTOM_NAME, Component.literal("Mutated result"));
            assertFalse(recipe.assemble(input, REGISTRIES).has(DataComponents.CUSTOM_NAME));
            assertFalse(recipe.matches(CraftingInput.of(2, 1, List.of(configured, new ItemStack(Items.STICK))), null));
            assertFalse(recipe.matches(CraftingInput.of(1, 1, List.of(stack(cover(1000)))), null));
        });
    }

    @Test
    void everyCoverPositionAcceptsCanonicalOrDetachedAliasWithoutChangingToolsOrOutputs() {
        for (String name : List.of("items", "fluids", "items_fluids", "prefix")) {
            SourceCraftingRecipe recipe = shaped(json(name));
            List<ItemStack> canonical = grid(name);
            List<Integer> positions = new ArrayList<>();
            for (int slot = 0; slot < 9; slot++) {
                if (id(canonical.get(slot)).equals(cover(1023)) || id(canonical.get(slot)).equals(cover(1024))) positions.add(slot);
            }
            for (int mask = 0; mask < (1 << positions.size()); mask++) {
                List<ItemStack> mixed = copies(canonical);
                for (int bit = 0; bit < positions.size(); bit++) {
                    int slot = positions.get(bit);
                    int coverId = id(canonical.get(slot)).equals(cover(1023)) ? 1023 : 1024;
                    if ((mask & (1 << bit)) != 0) mixed.set(slot, stack(alias(coverId)));
                }
                var before = copies(mixed);
                var input = input(mixed);
                assertTrue(recipe.matches(input, null), name + "/" + mask);
                assertEquals(machine(30256 + List.of("items", "fluids", "items_fluids", "prefix").indexOf(name)),
                    id(recipe.assemble(input, REGISTRIES)));
                var canonicalRemainders = recipe.getRemainingItems(input(canonical));
                var remainders = recipe.getRemainingItems(input);
                for (int slot = 0; slot < input.size(); slot++) {
                    assertTrue(ItemStack.matches(canonicalRemainders.get(slot), remainders.get(slot)));
                    assertTrue(ItemStack.matches(before.get(slot), mixed.get(slot)));
                }
            }
            for (int slot : positions) {
                int wrongId = id(canonical.get(slot)).equals(cover(1023)) ? 1024 : 1023;
                for (String wrong : List.of(cover(wrongId), alias(wrongId), cover(1000))) {
                    List<ItemStack> changed = copies(canonical); changed.set(slot, stack(wrong)); rejected(recipe, changed);
                }
            }
        }
    }

    @Test
    void detachedCoverResetsAcceptOnlyTheirOwnMediumAndReturnFreshCanonicalStacksAfterNetworkSync() {
        for (int coverId : new int[] {1023, 1024}) {
            String name = coverId == 1023 ? "reset_item_filter_cover" : "reset_fluid_filter_cover";
            SourceShapelessRecipe recipe = shapeless(json(name));
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
            try {
                SHAPELESS.streamCodec().encode(buffer, recipe);
                recipe = SHAPELESS.streamCodec().decode(buffer);
            } finally { buffer.release(); }
            ItemStack configured = stack(alias(coverId));
            configured.set(DataComponents.CUSTOM_NAME, Component.literal("Detached configured cover"));
            CompoundTag tag = new CompoundTag(); tag.putBoolean("inverted", true);
            configured.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            var input = CraftingInput.of(1, 1, List.of(configured));
            assertTrue(recipe.matches(input, null));
            ItemStack output = recipe.assemble(input, REGISTRIES);
            assertTrue(ItemStack.matches(stack(cover(coverId)), output));
            assertTrue(recipe.getRemainingItems(input).getFirst().isEmpty());
            assertTrue(configured.has(DataComponents.CUSTOM_NAME));
            assertTrue(configured.has(DataComponents.CUSTOM_DATA));
            assertFalse(recipe.matches(CraftingInput.of(1, 1, List.of(stack(alias(coverId == 1023 ? 1024 : 1023)))), null));
            assertFalse(recipe.matches(CraftingInput.of(2, 1, List.of(configured, new ItemStack(Items.STICK))), null));
        }
    }

    @Test
    void jsonAndNetworkRoundTripsPreserveEveryRecipeAndItsExecutableBindings() {
        EXPECTED.forEach((name, expected) -> {
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
            try {
                if (expected.pattern().isEmpty()) {
                    SourceShapelessRecipe recipe = shapeless(json(name));
                    SourceShapelessRecipe encoded = shapeless(SHAPELESS.codec().codec().encodeStart(
                        REGISTRIES.createSerializationContext(JsonOps.INSTANCE), recipe).getOrThrow().getAsJsonObject());
                    SHAPELESS.streamCodec().encode(buffer, encoded);
                    SourceShapelessRecipe copy = SHAPELESS.streamCodec().decode(buffer);
                    assertEquals(provenance(expected), copy.source());
                    assertTrue(copy.matches(CraftingInput.of(1, 1, List.of(stack(expected.result()))), null));
                    assertEquals(expected.result(), id(copy.getResultItem(REGISTRIES)));
                } else {
                    SourceCraftingRecipe recipe = shaped(json(name));
                    SourceCraftingRecipe encoded = shaped(SHAPED.codec().codec().encodeStart(
                        REGISTRIES.createSerializationContext(JsonOps.INSTANCE), recipe).getOrThrow().getAsJsonObject());
                    SHAPED.streamCodec().encode(buffer, encoded);
                    SourceCraftingRecipe copy = SHAPED.streamCodec().decode(buffer);
                    assertEquals(expected.pattern(), copy.pattern()); assertFalse(copy.mirrored());
                    assertEquals(provenance(expected), copy.source());
                    assertTrue(copy.matches(input(grid(name)), null), name);
                    assertEquals(expected.result(), id(copy.getResultItem(REGISTRIES)));
                }
                assertEquals(0, buffer.readableBytes());
            } finally { buffer.release(); }
        });
    }

    private static List<ItemStack> grid(String name) {
        Expected expected = EXPECTED.get(name);
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < 9; i++) slots.add(ItemStack.EMPTY);
        for (int y = 0; y < expected.pattern().size(); y++) for (int x = 0; x < expected.pattern().get(y).length(); x++) {
            char symbol = expected.pattern().get(y).charAt(x);
            ItemStack value = switch (symbol) {
                case ' ' -> ItemStack.EMPTY;
                case 'h' -> tool("hardhammer"); case 'w' -> tool("wrench");
                case 'd' -> tool("screwdriver"); case 'z' -> tool("bending_cylinder");
                case 'X' -> stack(FLUID_PIPE); case 'Y' -> stack(ITEM_PIPE);
                case 'M' -> form(name.equals("items") || name.equals("fluids") ? "casing_machine" : "casing_machine_double", "steel_galvanized");
                case 'S' -> form("screw", "aluminium");
                case 'P' -> name.equals("blank_cover") ? form("plate", "aluminium")
                    : form("plate_curved", name.startsWith("electrum") ? "electrum" : "steel_galvanized");
                case 'Q' -> stack(cover(1000)); case 'F' -> stack(cover(1024));
                case 'Z' -> name.endsWith("_cover") ? form("foil", "zinc") : stack(cover(name.equals("fluids") ? 1024 : 1023));
                default -> throw new IllegalArgumentException("Unknown expected symbol " + symbol);
            };
            slots.set(y * 3 + x, value);
        }
        return slots;
    }
    private static Map<String, String> provenance(Expected expected) {
        return Map.of("sourceEntryKey", "source/" + expected.path() + "#L" + expected.line() + "#" + expected.symbol()
            + "@3703e40308c8c030763fd6297dea8b210d2a77b1", "legacyPath", expected.path(),
            "legacyLines", Integer.toString(expected.line()), "legacySymbol", expected.symbol());
    }
    private static void assertMaterial(JsonObject binding, String form, String material) {
        assertEquals(Set.of("ingredient"), binding.keySet());
        JsonObject ingredient = binding.getAsJsonObject("ingredient");
        assertEquals("neoforge:components", ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_" + form, ingredient.get("items").getAsString());
        assertEquals("gt6modern:" + material, ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }
    private static void assertItem(JsonObject binding, String id) {
        assertEquals(Set.of("ingredient"), binding.keySet());
        assertEquals(id, binding.getAsJsonObject("ingredient").get("item").getAsString());
    }
    private static void assertCover(JsonObject binding, int id) {
        assertEquals(Set.of("ingredient"), binding.keySet());
        var alternatives = binding.getAsJsonArray("ingredient");
        assertEquals(2, alternatives.size());
        assertEquals(cover(id), alternatives.get(0).getAsJsonObject().get("item").getAsString());
        assertEquals(alias(id), alternatives.get(1).getAsJsonObject().get("item").getAsString());
    }
    private static String alias(int id) { return "gt6modern:" + (id == 1023 ? "item" : "fluid") + "_filter_cover"; }

    private static void assertTool(JsonObject binding, String role) {
        assertEquals(Set.of("tool"), binding.keySet()); assertEquals(role, binding.get("tool").getAsString());
    }
    private static void rejected(SourceCraftingRecipe recipe, List<ItemStack> slots) {
        assertFalse(recipe.matches(input(slots), null)); assertTrue(recipe.assemble(input(slots), REGISTRIES).isEmpty());
    }
    private static List<ItemStack> copies(List<ItemStack> slots) { return new ArrayList<>(slots.stream().map(ItemStack::copy).toList()); }
    private static CraftingInput input(List<ItemStack> slots) { return CraftingInput.of(3, 3, slots); }
    private static JsonObject json(String name) { return FilterBlockCraftingRecipeProvider.recipes().get(name); }
    private static SourceCraftingRecipe shaped(JsonObject json) { return SHAPED.codec().codec().parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow(); }
    private static SourceShapelessRecipe shapeless(JsonObject json) { return SHAPELESS.codec().codec().parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow(); }
    private static String id(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(); }
    private static String machine(int id) { return "gt6modern:machine/storage_item/" + id; }
    private static String cover(int id) { return "gt6modern:standalone_multi_item_technological_" + id; }
    private static ItemStack stack(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))); }
    private static ItemStack rawForm(String form, String material) {
        ItemStack stack = stack("gt6modern:form_" + form);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:" + material);
        return stack;
    }
    private static ItemStack form(String form, String material) { return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1); }
    private static ItemStack tool(String role) {
        ItemStack stack = stack("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, state(5_000, 0, "default", "steel"));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Filter " + role));
        return stack;
    }
    private static ToolItemState state(long damage, long capacity, String mode, String material) {
        return new ToolItemState(1, MaterialId.gt6Modern(material), MaterialId.gt6Modern("spruce"),
            100_000, damage, capacity, capacity, 0, mode);
    }
}
