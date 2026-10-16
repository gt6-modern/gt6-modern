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
import java.util.stream.Collectors;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Source contracts only; no synthetic circuit tags or native acquisition closure. */
class RobotArmCoverCraftingRecipeProviderTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static List<String[]> rows(String name) throws IOException {
        try (var input = RobotArmCoverCraftingRecipeProviderTest.class.getResourceAsStream(
                "/org/gt6modern/neoforge/attachment/" + name)) {
            assertNotNull(input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> line.split("\t", -1)).toList();
        }
    }

    @Test void tenRecipesPreserveLiteralIngredientsCountsAndNonMirroredPattern() throws IOException {
        var rows = rows("robot-arm-recipes-source.tsv");
        var recipes = RobotArmCoverCraftingRecipeProvider.recipes();
        assertEquals(10, rows.size());
        assertEquals(rows.stream().map(f -> f[0]).collect(Collectors.toSet()), recipes.keySet());
        for (var f : rows) {
            var recipe = recipes.get(f[0]);
            assertEquals("gt6modern:source_crafting", recipe.get("type").getAsString());
            assertFalse(recipe.get("mirrored").getAsBoolean(), "CR.DEF_REV excludes MIR");
            var pattern = recipe.getAsJsonArray("pattern").asList().stream().map(v -> v.getAsString()).toList();
            assertEquals(List.of(f[8].split("/")), pattern);
            assertNotEquals("SEP", pattern.get(2));
            for (int i = 0; i < 5; i++) {
                char symbol = "CMSPE".charAt(i);
                assertEquals(Integer.parseInt(f[9 + i]), pattern.stream().flatMapToInt(String::chars)
                    .filter(c -> c == symbol).count());
            }
            assertEquals(f[2], recipe.getAsJsonObject("result").get("id").getAsString());
            assertEquals(Integer.parseInt(f[14]), recipe.getAsJsonObject("result").get("count").getAsInt());
            assertRegistered(f[2]); assertRegistered(f[3]); assertRegistered(f[4]);
            var key = recipe.getAsJsonObject("key");
            assertEquals(Set.of("C", "M", "S", "P", "E"), key.keySet());
            assertEquals(f[3], ingredient(key, "M").get("item").getAsString());
            assertEquals(f[4], ingredient(key, "P").get("item").getAsString());
            assertEquals(f[7], ingredient(key, "E").get("tag").getAsString());
            assertFalse(ingredient(key, "E").has("item"));
            var choices = key.getAsJsonObject("C").getAsJsonArray("ingredient").asList().stream()
                .map(v -> v.getAsJsonObject().get("item").getAsString()).collect(Collectors.toSet());
            assertEquals(Set.of(f[5].split(",")), choices);
            choices.forEach(RobotArmCoverCraftingRecipeProviderTest::assertRegistered);
            var stick = ingredient(key, "S");
            assertEquals("neoforge:components", stick.get("type").getAsString());
            assertEquals("gt6modern:form_stick", stick.get("items").getAsString());
            assertEquals(f[6], stick.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            Ingredient actual = Ingredient.CODEC.parse(REG.createSerializationContext(JsonOps.INSTANCE), stick).getOrThrow();
            var valid = MaterialFormStacks.create(MaterialId.parse(f[6]), "stick", 1);
            assertTrue(actual.test(valid));
            var missing = valid.copy(); missing.remove(Gt6DataComponents.MATERIAL_ID.get()); assertFalse(actual.test(missing));
            var wrong = valid.copy(); wrong.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:copper"); assertFalse(actual.test(wrong));
            var source = recipe.getAsJsonObject("source");
            assertEquals("422", source.get("legacyLines").getAsString());
            assertEquals("CR.shaped", source.get("legacySymbol").getAsString());
            assertEquals("source/src/main/java/gregtech/items/MultiItemTechnological.java#L422#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1",
                source.get("sourceEntryKey").getAsString());
        }
    }

    @Test void emitsOnlySevenNativeCircuitRecipesWithoutInventingUpperTierInputs(@TempDir Path temp) throws Exception {
        new RobotArmCoverCraftingRecipeProvider(new PackOutput(temp)).run(CachedOutput.NO_CACHE).join();
        try (var files = Files.walk(temp)) { assertEquals(7, files.filter(Files::isRegularFile).count()); }
        assertEquals(Set.of("12080", "12081", "12082", "12083", "12084", "12085", "12086"),
            RobotArmCoverCraftingRecipeProvider.nativeCircuitRecipes().keySet());
        for (var entry : RobotArmCoverCraftingRecipeProvider.nativeCircuitRecipes().entrySet()) {
            Path file = temp.resolve("data/gt6modern/recipe/b04/robot_arm_cover/" + entry.getKey() + ".json");
            assertEquals(entry.getValue(), JsonParser.parseString(Files.readString(file)));
        }
    }

    @Test void sourceSubstitutionAndCurrentB01ProviderGapsStayDistinct(@TempDir Path temp) throws Exception {
        var rows = rows("robot-arm-circuit-providers-source.tsv");
        assertEquals(10, rows.size());
        new B01WorldResourceRecipeProvider(new PackOutput(temp)).run(CachedOutput.NO_CACHE).join();
        for (int tier = 0; tier < rows.size(); tier++) {
            var f = rows.get(tier);
            assertEquals(tier, Integer.parseInt(f[0]));
            Set<String> sourceNative = java.util.stream.IntStream.rangeClosed(Math.max(1, tier), 6)
                .mapToObj(i -> Integer.toString(30300 + i)).collect(Collectors.toSet());
            assertEquals(sourceNative, f[1].equals("-") ? Set.of() : Set.of(f[1].split(",")));
            for (String meta : sourceNative) assertRegistered("gt6modern:standalone_multi_item_technological_" + meta);
            Path tag = temp.resolve("data/gt6modern/tags/item/circuit" + tier + ".json");
            assertEquals(f[2].equals("PRESENT"), Files.exists(tag));
            if (!Files.exists(tag)) continue;
            var values = JsonParser.parseString(Files.readString(tag)).getAsJsonObject().getAsJsonArray("values")
                .asList().stream().map(v -> v.getAsString()).collect(Collectors.toSet());
            Set<String> expected = new java.util.HashSet<>();
            if (!f[3].equals("-")) expected.add("gt6modern:standalone_multi_item_technological_" + f[3]);
            if (!f[4].equals("-")) expected.add("#" + f[4]);
            assertEquals(expected, values);
        }
    }

    private static JsonObject ingredient(JsonObject key, String symbol) {
        return key.getAsJsonObject(symbol).getAsJsonObject("ingredient");
    }
    private static void assertRegistered(String id) {
        assertFalse(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))).isEmpty(), id);
    }
}
