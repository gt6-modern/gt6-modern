// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.SourceShapelessRecipe;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Real registered ingredients and reset serializer, without invented circuit tags/acquisition evidence. */
class RetrieverCoverCraftingRecipeProviderTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static List<String[]> rows() throws IOException {
        try (var input = RetrieverCoverCraftingRecipeProviderTest.class.getResourceAsStream("retriever-cover-recipe-source.tsv")) {
            assertNotNull(input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> line.split("\t", -1)).toList();
        }
    }

    @Test void sourceRowsPinTwoRecipesIngredientsQuantitiesAndProvenance() throws IOException {
        var recipes = RetrieverCoverCraftingRecipeProvider.recipes();
        var rows = rows();
        assertEquals(2, rows.size());
        assertEquals(Set.of("1031", "reset_1031"), recipes.keySet());
        for (var f : rows) {
            var json = recipes.get(f[0]);
            assertEquals(f[4], json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(Integer.parseInt(f[5]), json.getAsJsonObject("result").get("count").getAsInt());
            assertEquals(Set.of("id", "count"), json.getAsJsonObject("result").keySet());
            assertFalse(stack(f[4]).isEmpty());
            var source = json.getAsJsonObject("source");
            assertEquals(f[1], source.get("legacyLines").getAsString());
            assertEquals(f[2], source.get("legacySymbol").getAsString());
            assertEquals("src/main/java/gregtech/items/MultiItemTechnological.java", source.get("legacyPath").getAsString());
            assertEquals("source/src/main/java/gregtech/items/MultiItemTechnological.java#L" + f[1] + "#" + f[2]
                + "@3703e40308c8c030763fd6297dea8b210d2a77b1", source.get("sourceEntryKey").getAsString());
            if (f[0].equals("reset_1031")) {
                assertEquals("gt6modern:source_shapeless", json.get("type").getAsString());
                assertEquals(1, json.getAsJsonArray("ingredients").size());
                assertEquals(f[4], json.getAsJsonArray("ingredients").get(0).getAsJsonObject()
                    .getAsJsonObject("ingredient").get("item").getAsString());
                continue;
            }
            assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            var pattern = json.getAsJsonArray("pattern").asList().stream().map(v -> v.getAsString()).toList();
            assertEquals(List.of(f[3].split("/")), pattern);
            assertEquals(2, pattern.size()); assertTrue(pattern.stream().allMatch(row -> row.length() == 3));
            int[] counts = {8, 10, 12, 14};
            for (int i = 0; i < 4; i++) {
                char symbol = "RPCQ".charAt(i);
                assertEquals(Integer.parseInt(f[counts[i]]), pattern.stream().flatMapToInt(String::chars)
                    .filter(c -> c == symbol).count());
            }
            var keys = json.getAsJsonObject("key");
            assertEquals(Set.of("R", "P", "C", "Q"), keys.keySet());
            var plate = ingredient(keys, "R");
            assertEquals("neoforge:components", plate.get("type").getAsString());
            assertEquals(f[6], plate.get("items").getAsString());
            assertEquals(f[7], plate.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            Ingredient actual = Ingredient.CODEC.parse(REG.createSerializationContext(JsonOps.INSTANCE), plate).getOrThrow();
            var valid = MaterialFormStacks.create(MaterialId.parse(f[7]), "plate_curved", 1);
            assertTrue(actual.test(valid));
            var absent = valid.copy(); absent.remove(Gt6DataComponents.MATERIAL_ID.get()); assertFalse(actual.test(absent));
            assertFalse(actual.test(MaterialFormStacks.create(MaterialId.gt6Modern("gold"), "plate_curved", 1)));
            assertFalse(actual.test(MaterialFormStacks.create(MaterialId.gt6Modern("electrum"), "plate", 1)));
            assertEquals(f[9], ingredient(keys, "P").get("item").getAsString());
            assertEquals(f[11], ingredient(keys, "C").get("tag").getAsString());
            assertEquals(Set.of("tag"), ingredient(keys, "C").keySet());
            assertEquals(f[13], ingredient(keys, "Q").get("item").getAsString());
            for (String symbol : List.of("P", "Q")) {
                var literal = ingredient(keys, symbol);
                Ingredient item = Ingredient.CODEC.parse(REG.createSerializationContext(JsonOps.INSTANCE), literal).getOrThrow();
                assertTrue(item.test(stack(literal.get("item").getAsString())));
                assertFalse(item.test(stack("gt6modern:standalone_multi_item_technological_12060")));
            }
        }
    }

    @Test void actualResetSerializerConsumesOneSlotAndProducesFreshConfiguration() {
        var json = RetrieverCoverCraftingRecipeProvider.recipes().get("reset_1031");
        var recipe = new SourceShapelessRecipe.Serializer().codec().codec()
            .parse(REG.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
        var configured = stack("gt6modern:standalone_multi_item_technological_1031");
        CompoundTag tag = new CompoundTag(); tag.putBoolean("inverted", true); tag.putString("filter", "configured");
        configured.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        configured.set(DataComponents.CUSTOM_NAME, Component.literal("Configured retriever"));
        var input = CraftingInput.of(1, 1, List.of(configured));
        assertTrue(recipe.matches(input, null));
        var result = recipe.assemble(input, REG);
        assertTrue(result.is(configured.getItem())); assertEquals(1, result.getCount());
        assertFalse(result.has(DataComponents.CUSTOM_DATA)); assertFalse(result.has(DataComponents.CUSTOM_NAME));
        assertTrue(recipe.getRemainingItems(input).getFirst().isEmpty());
        assertTrue(configured.has(DataComponents.CUSTOM_DATA));
        result.set(DataComponents.CUSTOM_NAME, Component.literal("Mutated result"));
        assertFalse(recipe.assemble(input, REG).has(DataComponents.CUSTOM_NAME));
        assertFalse(recipe.matches(CraftingInput.of(2, 1, List.of(configured, configured.copy())), null));
        assertFalse(recipe.matches(CraftingInput.of(2, 1, List.of(configured, new ItemStack(Items.STICK))), null));
        assertFalse(recipe.matches(CraftingInput.of(1, 1, List.of(stack("gt6modern:standalone_multi_item_technological_1023"))), null));
    }

    @Test void isolatedProviderWritesExactlyItsTwoRecipesAndNoTags(@TempDir Path temp) throws Exception {
        new RetrieverCoverCraftingRecipeProvider(new PackOutput(temp)).run(CachedOutput.NO_CACHE).join();
        try (var files = Files.walk(temp)) { assertEquals(2, files.filter(Files::isRegularFile).count()); }
        for (var entry : RetrieverCoverCraftingRecipeProvider.recipes().entrySet()) {
            var path = temp.resolve("data/gt6modern/recipe/b04/retriever_cover/" + entry.getKey() + ".json");
            assertEquals(entry.getValue(), JsonParser.parseString(Files.readString(path)));
        }
    }
    private static JsonObject ingredient(JsonObject keys, String symbol) {
        return keys.getAsJsonObject(symbol).getAsJsonObject("ingredient");
    }
    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }
}
