// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CraftingCoverCraftingRecipeProviderTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void exactPinnedRecipeUsesRealBlankAndVerticalShape() {
        var recipes = CraftingCoverCraftingRecipeProvider.recipes();
        assertEquals(Set.of("1001"), recipes.keySet());
        var json = recipes.get("1001");
        assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
        assertFalse(json.get("mirrored").getAsBoolean());
        assertEquals(List.of("C", "Q"), json.getAsJsonArray("pattern").asList().stream().map(v -> v.getAsString()).toList());
        var key = json.getAsJsonObject("key");
        assertEquals(Set.of("C", "Q"), key.keySet());
        assertEquals("minecraft:crafting_table", key.getAsJsonObject("C").getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("gt6modern:standalone_multi_item_technological_1000", key.getAsJsonObject("Q").getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("gt6modern:standalone_multi_item_technological_1001", json.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, json.getAsJsonObject("result").get("count").getAsInt());
        var source = json.getAsJsonObject("source");
        assertEquals("140", source.get("legacyLines").getAsString());
        assertEquals("CR.shaped", source.get("legacySymbol").getAsString());
        assertEquals("src/main/java/gregtech/items/MultiItemTechnological.java", source.get("legacyPath").getAsString());
        assertEquals("source/src/main/java/gregtech/items/MultiItemTechnological.java#L140#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1", source.get("sourceEntryKey").getAsString());
    }

    @Test void actualSerializerMatchesRealItemsAndReturnsFreshSingleOutput() {
        var recipe = recipe();
        var table = new ItemStack(Items.CRAFTING_TABLE); var blank = cover(1000);
        assertFalse(blank.isEmpty()); assertFalse(cover(1001).isEmpty());
        var input = CraftingInput.of(1, 2, List.of(table, blank));
        assertTrue(recipe.matches(input, null));
        var result = recipe.assemble(input, REG);
        assertTrue(result.is(cover(1001).getItem())); assertEquals(1, result.getCount());
        result.setCount(19); assertEquals(1, recipe.assemble(input, REG).getCount());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        assertEquals(1, table.getCount()); assertEquals(1, blank.getCount());
        assertFalse(recipe.matches(CraftingInput.of(1, 2, List.of(blank, table)), null));
        assertFalse(recipe.matches(CraftingInput.of(2, 1, List.of(table, blank)), null));
        for (var wrong : List.of(ItemStack.EMPTY, new ItemStack(Items.IRON_NUGGET), cover(1001))) {
            assertFalse(recipe.matches(CraftingInput.of(1, 2, List.of(table, wrong)), null));
        }
        assertFalse(recipe.matches(CraftingInput.of(1, 2, List.of(new ItemStack(Items.DIRT), blank)), null));
        var grid = new ArrayList<ItemStack>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        grid.set(5, table); grid.set(8, blank);
        assertTrue(recipe.matches(CraftingInput.of(3, 3, grid), null));
        grid.set(0, new ItemStack(Items.DIRT));
        assertFalse(recipe.matches(CraftingInput.of(3, 3, grid), null));
    }

    @Test void isolatedProviderWritesOnlyItsRecipe(@TempDir Path temp) throws Exception {
        new CraftingCoverCraftingRecipeProvider(new PackOutput(temp)).run(CachedOutput.NO_CACHE).join();
        try (var files = Files.walk(temp)) { assertEquals(1, files.filter(Files::isRegularFile).count()); }
        assertEquals(CraftingCoverCraftingRecipeProvider.recipes().get("1001"), JsonParser.parseString(Files.readString(
            temp.resolve("data/gt6modern/recipe/b04/crafting_cover/1001.json"))));
    }

    private static SourceCraftingRecipe recipe() {
        return new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),
            CraftingCoverCraftingRecipeProvider.recipes().get("1001")).getOrThrow();
    }
    private static ItemStack cover(int id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + id)));
    }
}
