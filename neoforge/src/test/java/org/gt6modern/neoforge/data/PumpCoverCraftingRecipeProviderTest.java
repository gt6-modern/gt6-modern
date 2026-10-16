// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;

class PumpCoverCraftingRecipeProviderTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer SERIALIZER = new SourceCraftingRecipe.Serializer();

    @Test void allTenMatchIndependentSourceRowsAndActualRegisteredProviders() throws Exception {
        var recipes = PumpCoverCraftingRecipeProvider.recipes();
        var rows = sourceRows();
        assertEquals(10, rows.size());
        assertEquals(10, recipes.size());
        var expectedIds = new HashSet<String>();
        var catalog = CompleteContentCatalog.loadDefault();
        for (var row : rows) {
            assertTrue(expectedIds.add(row[0]));
            var json = recipes.get(row[0]);
            assertNotNull(json);
            assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
            assertEquals(Boolean.parseBoolean(row[13]), json.get("mirrored").getAsBoolean());
            var recipe = decode(json);
            assertEquals(List.of(row[5].split("/")), recipe.pattern());
            assertFalse(recipe.mirrored());
            assertEquals(row[1], json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(Integer.parseInt(row[12]), recipe.getResultItem(REG).getCount());
            assertEquals("419", recipe.source().get("legacyLines"));
            assertEquals("src/main/java/gregtech/items/MultiItemTechnological.java", recipe.source().get("legacyPath"));
            assertEquals("CR.shaped", recipe.source().get("legacySymbol"));
            assertEquals("source/src/main/java/gregtech/items/MultiItemTechnological.java#L419#CR.shaped@"
                + "3703e40308c8c030763fd6297dea8b210d2a77b1", recipe.source().get("sourceEntryKey"));
            var keys = json.getAsJsonObject("key");
            assertEquals(java.util.Set.of("T", "X", "P", "O", "M", "d", "w"), keys.keySet());
            for (var binding : List.of(new String[]{"T", row[6], row[3]}, new String[]{"X", row[7], row[3]},
                    new String[]{"P", row[8], row[3]}, new String[]{"O", row[9], row[4]})) {
                var ingredient = keys.getAsJsonObject(binding[0]).getAsJsonObject("ingredient");
                assertEquals("neoforge:components", ingredient.get("type").getAsString());
                assertEquals(binding[1], ingredient.get("items").getAsString());
                assertEquals(binding[2], ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
                assertTrue(catalog.supports(MaterialId.parse(binding[2]), binding[1].substring("gt6modern:form_".length())));
            }
            assertEquals(row[2], keys.getAsJsonObject("M").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals(row[10], keys.getAsJsonObject("d").get("tool").getAsString());
            assertEquals(row[11], keys.getAsJsonObject("w").get("tool").getAsString());
            // Catalog existence is backed by live registry lookup, not an invented material/carrier.
            assertFalse(stack(row[1]).isEmpty());
            assertFalse(stack(row[2]).isEmpty());
            var input = input(grid(row));
            assertTrue(recipe.matches(input, null));
            assertTrue(ItemStack.matches(stack(row[1]), recipe.assemble(input, REG)));
            assertTrue(recipe.canCraftInDimensions(3, 3));
            assertFalse(recipe.canCraftInDimensions(2, 3));
            assertFalse(recipe.canCraftInDimensions(3, 2));
        }
        assertEquals(expectedIds, recipes.keySet());
    }

    @Test void missingWrongAndMirroredSlotsRejectForEveryTier() throws Exception {
        for (var row : sourceRows()) {
            var recipe = decode(PumpCoverCraftingRecipeProvider.recipes().get(row[0]));
            var valid = grid(row);
            for (int slot = 0; slot < 9; slot++) {
                assertRejected(recipe, valid, slot, ItemStack.EMPTY);
                assertRejected(recipe, valid, slot, new ItemStack(Items.DIRT));
            }
            for (int slot : List.of(0, 1, 4, 8)) {
                String form = switch (slot) { case 0, 8 -> "screw"; case 1 -> "rotor"; default -> "plate_curved"; };
                assertRejected(recipe, valid, slot, form(form, row[3].equals("gt6modern:tin_alloy")
                    ? "gt6modern:steel_galvanized" : "gt6modern:tin_alloy"));
                assertRejected(recipe, valid, slot, stack("gt6modern:form_" + form)); // missing material component
            }
            assertRejected(recipe, valid, 4, form("plate", row[3]));
            assertRejected(recipe, valid, 2, form("ring", row[3]));
            assertRejected(recipe, valid, 6, form("ring", row[3]));
            assertRejected(recipe, valid, 7, stack(row[2].endsWith("12000")
                ? "gt6modern:standalone_multi_item_technological_12001"
                : "gt6modern:standalone_multi_item_technological_12000"));
            assertRejected(recipe, valid, 3, tool("wrench", 0));
            assertRejected(recipe, valid, 5, tool("screwdriver", 0));
            assertRejected(recipe, valid, 3, tool("screwdriver", 100_000));
            assertRejected(recipe, valid, 5, tool("wrench", 100_000));
            assertRejected(recipe, valid, 3, stack("gt6modern:standalone_tool_screwdriver"));
            assertRejected(recipe, valid, 5, stack("gt6modern:standalone_tool_wrench"));
            var mirror = new ArrayList<>(valid);
            for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) mirror.set(y * 3 + x, valid.get(y * 3 + 2 - x));
            assertFalse(recipe.matches(input(mirror), null));
            assertTrue(recipe.assemble(input(mirror), REG).isEmpty());
        }
    }

    @Test void actualToolsRemainWithSourceCraftingWearAndInputsAreNotMutated() throws Exception {
        for (var row : sourceRows()) {
            var recipe = decode(PumpCoverCraftingRecipeProvider.recipes().get(row[0]));
            var grid = grid(row);
            grid.set(3, tool("screwdriver", 37));
            grid.set(5, tool("wrench", 51));
            var before = grid.stream().map(ItemStack::copy).toList();
            var input = input(grid);
            assertTrue(recipe.matches(input, null));
            var result = recipe.assemble(input, REG);
            var remaining = recipe.getRemainingItems(input);
            assertEquals(1, result.getCount());
            for (int slot = 0; slot < 9; slot++) {
                assertTrue(ItemStack.matches(before.get(slot), grid.get(slot)));
                if (slot == 3 || slot == 5) {
                    assertEquals(1, remaining.get(slot).getCount());
                    assertTrue(remaining.get(slot).is(grid.get(slot).getItem()));
                    var original = ToolItemStateAdapter.read(grid.get(slot)).orElseThrow();
                    var after = ToolItemStateAdapter.read(remaining.get(slot)).orElseThrow();
                    assertEquals(original.use(slot == 3 ? 400 : 800, true).orElseThrow(), after);
                    assertEquals(slot == 3 ? 437 : 851, after.damage());
                } else assertTrue(remaining.get(slot).isEmpty());
            }
            result.setCount(8);
            assertEquals(1, recipe.assemble(input, REG).getCount());
        }
    }

    @Test void codecAndNetworkRoundTripRetainAllTenRealMatchesAndToolRemainders() throws Exception {
        for (var row : sourceRows()) {
            var recipe = decode(PumpCoverCraftingRecipeProvider.recipes().get(row[0]));
            recipe = decode(SERIALIZER.codec().codec().encodeStart(REG.createSerializationContext(JsonOps.INSTANCE), recipe)
                .getOrThrow().getAsJsonObject());
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REG);
            try {
                SERIALIZER.streamCodec().encode(buffer, recipe);
                var copy = SERIALIZER.streamCodec().decode(buffer);
                assertEquals(0, buffer.readableBytes());
                assertEquals(recipe.source(), copy.source());
                assertEquals(List.of("TXO", "dPw", "OMT"), copy.pattern());
                assertFalse(copy.mirrored());
                var input = input(grid(row));
                assertTrue(copy.matches(input, null));
                assertTrue(ItemStack.matches(stack(row[1]), copy.assemble(input, REG)));
                assertEquals(400, ToolItemStateAdapter.read(copy.getRemainingItems(input).get(3)).orElseThrow().damage());
                assertEquals(800, ToolItemStateAdapter.read(copy.getRemainingItems(input).get(5)).orElseThrow().damage());
            } finally { buffer.release(); }
        }
    }

    private static void assertRejected(SourceCraftingRecipe recipe, List<ItemStack> valid, int slot, ItemStack wrong) {
        var changed = new ArrayList<>(valid); changed.set(slot, wrong);
        assertFalse(recipe.matches(input(changed), null), "slot " + slot + ": " + wrong);
        assertTrue(recipe.assemble(input(changed), REG).isEmpty());
    }
    private static SourceCraftingRecipe decode(JsonObject json) {
        return SERIALIZER.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
    }
    private static CraftingInput input(List<ItemStack> grid) { return CraftingInput.of(3, 3, grid); }
    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }
    private static ItemStack form(String form, String material) {
        return MaterialFormStacks.create(MaterialId.parse(material), form, 1);
    }
    private static ItemStack tool(String role, long damage) {
        var stack = stack("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100_000, damage, 0, 0, 0, "default"));
        return stack;
    }
    private static List<ItemStack> grid(String[] row) {
        // Position-by-position transcription of TXO/dPw/OMT, not derived from provider/profile.
        return new ArrayList<>(List.of(form("screw", row[3]), form("rotor", row[3]), form("ring", row[4]),
            tool("screwdriver", 0), form("plate_curved", row[3]), tool("wrench", 0),
            form("ring", row[4]), stack(row[2]), form("screw", row[3])));
    }
    private static List<String[]> sourceRows() throws Exception {
        try (var input = PumpCoverCraftingRecipeProviderTest.class.getResourceAsStream(
                "/org/gt6modern/neoforge/attachment/pump-recipes-source.tsv")) {
            assertNotNull(input);
            try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                return reader.lines().filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .map(line -> line.split("\t", -1)).toList();
            }
        }
    }
}
