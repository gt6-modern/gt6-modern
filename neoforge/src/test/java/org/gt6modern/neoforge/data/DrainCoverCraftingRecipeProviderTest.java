// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Actual serializer and registered-stack contracts; all authored tests NOT_RUN. */
class DrainCoverCraftingRecipeProviderTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @Test void independentRecipeRowPinsShapeIdentityMaterialAndSource() throws IOException {
        String[] f;
        try (var input = getClass().getResourceAsStream("drain-cover-recipe-source.tsv")) {
            assertNotNull(input);
            var rows = new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                .filter(s -> !s.isBlank() && !s.startsWith("#")).toList();
            assertEquals(1, rows.size()); f = rows.getFirst().split("\t", -1);
        }
        var recipes = DrainCoverCraftingRecipeProvider.recipes();
        assertEquals(Set.of(f[0]), recipes.keySet());
        var json = recipes.get(f[0]);
        assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
        assertFalse(json.get("mirrored").getAsBoolean());
        assertEquals(List.of(f[2].split("/")), json.getAsJsonArray("pattern").asList().stream().map(v -> v.getAsString()).toList());
        assertEquals(f[3], json.getAsJsonObject("result").get("id").getAsString());
        assertEquals(Integer.parseInt(f[4]), json.getAsJsonObject("result").get("count").getAsInt());
        assertFalse(stack(f[3]).isEmpty());
        assertEquals("ANY.Iron", f[5]);
        assertEquals(800, Integer.parseInt(f[6])); assertEquals(0, Integer.parseInt(f[7]));
        var source = json.getAsJsonObject("source");
        assertEquals(f[1], source.get("legacyLines").getAsString());
        assertEquals("CR.shaped", source.get("legacySymbol").getAsString());
        assertEquals("src/main/java/gregtech/items/MultiItemTechnological.java", source.get("legacyPath").getAsString());
        assertEquals("source/src/main/java/gregtech/items/MultiItemTechnological.java#L" + f[1]
            + "#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1", source.get("sourceEntryKey").getAsString());
        assertEquals("craftingToolWrench", json.getAsJsonObject("key").getAsJsonObject("w").get("tool").getAsString());
        assertEquals(Set.of("R", "w"), json.getAsJsonObject("key").keySet());
        var alternatives = json.getAsJsonObject("key").getAsJsonObject("R").getAsJsonArray("ingredient");
        Set<String> materials = new java.util.HashSet<>();
        for (var value : alternatives) {
            var ingredient = value.getAsJsonObject();
            assertEquals("gt6modern:form_stick", ingredient.get("items").getAsString());
            assertTrue(materials.add(ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
        }
        assertEquals(RuleMaterialProfiles.members("Iron").stream().map(p -> p.materialId().toString()).collect(java.util.stream.Collectors.toSet()), materials);
        assertTrue(materials.contains("gt6modern:iron")); assertTrue(materials.contains("gt6modern:steel"));
        assertFalse(materials.contains("gt6modern:copper"));
    }
    @Test void actualSerializerConsumesPartsReturnsPaidToolsAndFreshOutput() {
        var recipe = recipe(); var grid = grid(); var input = input(grid);
        assertTrue(recipe.matches(input, null));
        var result = recipe.assemble(input, REG);
        assertTrue(result.is(stack("gt6modern:standalone_multi_item_technological_1020").getItem()));
        assertEquals(1, result.getCount()); result.setCount(7);
        assertEquals(1, recipe.assemble(input, REG).getCount());
        var remainder = recipe.getRemainingItems(input);
        for (int slot = 0; slot < grid.size(); slot++) {
            var before = ToolItemStateAdapter.read(grid.get(slot));
            if (before.isEmpty()) assertTrue(remainder.get(slot).isEmpty());
            else {
                assertEquals(slot == 4 ? 800 : 400, ToolItemStateAdapter.read(remainder.get(slot)).orElseThrow().damage());
                assertEquals(0, before.orElseThrow().damage());
                assertTrue(remainder.get(slot).is(grid.get(slot).getItem()));
            }
            var missing = grid(); missing.set(slot, ItemStack.EMPTY); assertFalse(recipe.matches(input(missing), null));
            var wrong = grid(); wrong.set(slot, new ItemStack(Items.DIRT)); assertFalse(recipe.matches(input(wrong), null));
        }
    }

    @Test void actualIronSteelFamilyAcceptsEveryMemberAndRejectsOtherMetalsAndForms() {
        var recipe = recipe();
        for (var member : RuleMaterialProfiles.members("Iron")) {
            var grid = grid(); grid.set(0, MaterialFormStacks.create(member.materialId(), "stick", 1));
            assertTrue(recipe.matches(input(grid), null), member.materialId().toString());
        }
        for (var wrong : List.of(form("stick", "copper"), form("stick", "brass"), form("stick_long", "iron"), form("plate", "iron"))) {
            var grid = grid(); grid.set(0, wrong); assertFalse(recipe.matches(input(grid), null));
        }
    }

    @Test void isolatedProviderWritesOnlyOneRecipeAndNoTags(@TempDir Path temp) throws Exception {
        new DrainCoverCraftingRecipeProvider(new PackOutput(temp)).run(CachedOutput.NO_CACHE).join();
        try (var files = Files.walk(temp)) { assertEquals(1, files.filter(Files::isRegularFile).count()); }
        assertEquals(DrainCoverCraftingRecipeProvider.recipes().get("1020"), JsonParser.parseString(Files.readString(
            temp.resolve("data/gt6modern/recipe/b04/drain_cover/1020.json"))));
    }
    private static SourceCraftingRecipe recipe() {
        return new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),
            DrainCoverCraftingRecipeProvider.recipes().get("1020")).getOrThrow();
    }
    private static List<ItemStack> grid() { return new ArrayList<>(List.of(form("stick", "iron"), form("stick", "iron"), form("stick", "iron"), form("stick", "iron"), tool("wrench"), form("stick", "iron"), form("stick", "iron"), form("stick", "iron"), form("stick", "iron"))); }
    private static CraftingInput input(List<ItemStack> grid) { return CraftingInput.of(3, 3, grid); }
    private static ItemStack stack(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))); }
    private static ItemStack form(String form, String material) { return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1); }
    private static ItemStack tool(String role) {
        var stack = stack("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, 0, 0, 0, 0, "default"));
        return stack;
    }
}
