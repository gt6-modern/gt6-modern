// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConstructionFoamSprayRecipeProviderTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void actualCraftingConsumesTinAndRedstoneAndDamagesTools() {
        var recipe = recipe();
        var grid = grid();
        var input = CraftingInput.of(2, 2, grid);
        assertTrue(recipe.matches(input, null));
        var result = recipe.assemble(input, REG);
        assertTrue(result.is(stack("gt6modern:standalone_multi_item_random_tools_999").getItem()));
        assertEquals(1, result.getCount());
        var remainder = recipe.getRemainingItems(input);
        assertTrue(remainder.get(0).isEmpty());
        assertTrue(remainder.get(2).isEmpty());
        for (int slot : List.of(1, 3)) {
            assertTrue(remainder.get(slot).is(grid.get(slot).getItem()));
            assertEquals(slot == 1 ? 400 : 100, ToolItemStateAdapter.read(remainder.get(slot)).orElseThrow().damage());
            assertEquals(0, ToolItemStateAdapter.read(grid.get(slot)).orElseThrow().damage());
        }
        for (int slot = 0; slot < 4; slot++) {
            var missing = grid(); missing.set(slot, ItemStack.EMPTY);
            assertFalse(recipe.matches(CraftingInput.of(2, 2, missing), null));
            var wrong = grid(); wrong.set(slot, new ItemStack(Items.DIRT));
            assertFalse(recipe.matches(CraftingInput.of(2, 2, wrong), null));
        }
        var wrongTin = grid();
        wrongTin.set(2, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate_curved", 1));
        assertFalse(recipe.matches(CraftingInput.of(2, 2, wrongTin), null));
        var mirrored = List.of(grid.get(1), grid.get(0), grid.get(3), grid.get(2));
        assertFalse(recipe.matches(CraftingInput.of(2, 2, mirrored), null));
    }

    @Test void exactSourceShapeAndOnlyReviewedOutputAreGenerated(@TempDir Path temp) throws Exception {
        var json = ConstructionFoamSprayRecipeProvider.recipe();
        assertFalse(json.get("mirrored").getAsBoolean());
        assertEquals(List.of("Rf", "Cs"), json.getAsJsonArray("pattern").asList().stream().map(e -> e.getAsString()).toList());
        assertEquals("240", json.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("craftingToolFile", json.getAsJsonObject("key").getAsJsonObject("f").get("tool").getAsString());
        assertEquals("craftingToolSaw", json.getAsJsonObject("key").getAsJsonObject("s").get("tool").getAsString());
        var provider = new ConstructionFoamSprayRecipeProvider(new PackOutput(temp));
        assertFalse(provider.getName().isBlank());
        provider.run(CachedOutput.NO_CACHE).join();
        var output = temp.resolve("data/gt6modern/recipe/b04/empty_spray_can.json");
        assertEquals(json, JsonParser.parseString(Files.readString(output)));
        byte[] first = Files.readAllBytes(output);
        provider.run(CachedOutput.NO_CACHE).join();
        assertArrayEquals(first, Files.readAllBytes(output));
        try (var files = Files.walk(temp)) { assertEquals(1, files.filter(Files::isRegularFile).count()); }
    }

    private static SourceCraftingRecipe recipe() {
        return new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),
            ConstructionFoamSprayRecipeProvider.recipe()).getOrThrow();
    }
    private static List<ItemStack> grid() {
        return new ArrayList<>(List.of(new ItemStack(Items.REDSTONE), tool("file"),
            MaterialFormStacks.create(MaterialId.gt6Modern("tin"), "plate_curved", 1), tool("saw")));
    }
    private static ItemStack stack(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))); }
    private static ItemStack tool(String role) {
        var stack = stack("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, 0, 0, 0, 0, "default"));
        return stack;
    }
}
