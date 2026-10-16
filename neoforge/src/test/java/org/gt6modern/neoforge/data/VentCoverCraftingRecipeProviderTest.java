// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Serializer, registered input and packaged consumer-recipe contracts. */
class VentCoverCraftingRecipeProviderTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void registeredDatagenPublishesTheConsumerRecipe() throws Exception {
        try (var stream = getClass().getResourceAsStream(
                "/data/gt6modern/recipe/b04/vent_cover/1022.json")) {
            assertNotNull(stream, "Run official datagen: this recipe must ship in the server datapack");
            assertEquals(VentCoverCraftingRecipeProvider.recipeJson(), JsonParser.parseString(
                new String(stream.readAllBytes(), StandardCharsets.UTF_8)));
        }
    }


    @Test void sourceRowPinsRecipeAndActualIronFamilyIngredients() throws Exception {
        String[] row;
        try (var input = getClass().getResourceAsStream("vent-cover-recipe-source.tsv")) {
            assertNotNull(input);
            var rows = new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                .filter(line -> !line.startsWith("#") && !line.isBlank()).toList();
            assertEquals(1, rows.size()); row = rows.getFirst().split("\t");
        }
        var pinnedFamily = java.util.Arrays.stream(row[8].split(","))
            .map(name -> "gt6modern:" + name).collect(Collectors.toSet());
        assertEquals(pinnedFamily, RuleMaterialProfiles.members("Iron").stream()
            .map(profile -> profile.materialId().toString()).collect(Collectors.toSet()));
        var json = VentCoverCraftingRecipeProvider.recipeJson();
        assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
        assertFalse(json.get("mirrored").getAsBoolean());
        var pattern = json.getAsJsonArray("pattern").asList().stream().map(value -> value.getAsString()).toList();
        assertEquals(List.of(row[2].split("/")), pattern);
        assertEquals(Integer.parseInt(row[4]), pattern.stream().flatMapToInt(String::chars).filter(c -> c == 'R').count());
        assertEquals(Integer.parseInt(row[6]), pattern.stream().flatMapToInt(String::chars).filter(c -> c == 'X').count());
        assertEquals("gt6modern:standalone_multi_item_technological_" + row[0], json.getAsJsonObject("result").get("id").getAsString());
        assertEquals(Integer.parseInt(row[7]), json.getAsJsonObject("result").get("count").getAsInt());
        assertEquals(row[1], json.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("source/src/main/java/gregtech/items/MultiItemTechnological.java#L161#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1",
            json.getAsJsonObject("source").get("sourceEntryKey").getAsString());
        assertEquals(Set.of("R", "X"), json.getAsJsonObject("key").keySet());
        for (String symbol : List.of("R", "X")) {
            String form = symbol.equals("R") ? "stick" : "rotor";
            String group = symbol.equals("R") ? row[3] : row[5];
            var alternatives = json.getAsJsonObject("key").getAsJsonObject(symbol).getAsJsonArray("ingredient");
            var expected = RuleMaterialProfiles.members(group).stream().map(p -> p.materialId())
                .filter(material -> CompleteContentCatalog.loadDefault().supports(material, form))
                .map(Object::toString).collect(Collectors.toSet());
            assertEquals(expected, alternatives.asList().stream().map(value -> value.getAsJsonObject()
                .getAsJsonObject("components").get("gt6modern:material_id").getAsString()).collect(Collectors.toSet()));
            assertEquals(expected.size(), alternatives.size());
            assertTrue(expected.contains("gt6modern:iron")); assertTrue(expected.contains("gt6modern:steel"));
            Ingredient actual = Ingredient.CODEC.parse(REG.createSerializationContext(JsonOps.INSTANCE), alternatives).getOrThrow();
            for (String material : expected) assertTrue(actual.test(MaterialFormStacks.create(MaterialId.parse(material), form, 1)));
            assertFalse(actual.test(MaterialFormStacks.create(MaterialId.gt6Modern("copper"), form, 1)));
            var absent = MaterialFormStacks.create(MaterialId.gt6Modern("iron"), form, 1);
            absent.remove(Gt6DataComponents.MATERIAL_ID.get()); assertFalse(actual.test(absent));
            assertFalse(actual.test(MaterialFormStacks.create(MaterialId.gt6Modern("iron"), "plate", 1)));
        }
    }

    @Test void actualSerializerAcceptsMixedFamilySlotsAndRejectsIncompleteOrWrongForm() {
        var recipe = new SourceCraftingRecipe.Serializer().codec().codec().parse(
            REG.createSerializationContext(JsonOps.INSTANCE), VentCoverCraftingRecipeProvider.recipeJson()).getOrThrow();
        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < 9; i++) inputs.add(MaterialFormStacks.create(
            MaterialId.gt6Modern(i % 2 == 0 ? "iron" : "steel"), i == 4 ? "rotor" : "stick", 1));
        var input = CraftingInput.of(3, 3, inputs);
        assertTrue(recipe.matches(input, null));
        var output = recipe.assemble(input, REG);
        assertEquals("gt6modern:standalone_multi_item_technological_1022", BuiltInRegistries.ITEM.getKey(output.getItem()).toString());
        assertEquals(1, output.getCount());
        output.setCount(12);
        assertEquals(1, recipe.assemble(input, REG).getCount(), "Fresh result on repeated lookup");
        assertEquals(1, recipe.getResultItem(REG).getCount());
        assertTrue(inputs.stream().allMatch(stack -> stack.getCount() == 1), "Preview never consumes input");
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        var invalid = new ArrayList<>(inputs); invalid.set(0, ItemStack.EMPTY);
        assertFalse(recipe.matches(CraftingInput.of(3, 3, invalid), null));
        assertTrue(recipe.assemble(CraftingInput.of(3, 3, invalid), REG).isEmpty(),
            "Prior valid lookup must not cache a result for an invalid grid");
        invalid = new ArrayList<>(inputs); invalid.set(4, MaterialFormStacks.create(MaterialId.gt6Modern("iron"), "stick", 1));
        assertFalse(recipe.matches(CraftingInput.of(3, 3, invalid), null));
        assertTrue(recipe.assemble(CraftingInput.of(3, 3, invalid), REG).isEmpty(),
            "Prior valid lookup must not cache a result for an invalid grid");
    }

    @Test void isolatedProviderWritesOneRecipeAndNoTags(@TempDir Path temp) throws Exception {
        new VentCoverCraftingRecipeProvider(new PackOutput(temp)).run(CachedOutput.NO_CACHE).join();
        try (var files = Files.walk(temp)) { assertEquals(1, files.filter(Files::isRegularFile).count()); }
        assertEquals(VentCoverCraftingRecipeProvider.recipeJson(), JsonParser.parseString(Files.readString(
            temp.resolve("data/gt6modern/recipe/b04/vent_cover/1022.json"))));
    }
}
