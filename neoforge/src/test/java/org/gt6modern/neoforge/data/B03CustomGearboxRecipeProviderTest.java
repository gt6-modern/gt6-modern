// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.network.RegistryFriendlyByteBuf;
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

class B03CustomGearboxRecipeProviderTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer SERIALIZER = new SourceCraftingRecipe.Serializer();
    private static final List<String> MATERIALS = List.of("brass", "arsenic_copper", "arsenic_bronze", "wood_treated",
        "bronze", "steel", "titanium", "tungstensteel", "iridium", "titanium_iridium", "trinitanium", "trinaquadalloy", "adamantium");

    @Test void allTwentySixRecipesDecodeRoundTripAndMatchTheirActualRegisteredInputs() {
        var recipes = B03CustomGearboxRecipeProvider.recipes();
        for (int index = 0; index < 13; index++) {
            int id = 24779 + index * 10;
            for (boolean box : List.of(true, false)) {
                SourceCraftingRecipe recipe = parse(recipes.get((box ? "custom_gearbox_" + id : "medium_axle_" + (id - 8))));
                CraftingInput input = input(box ? boxInputs(index, "lubricant") : axleInputs(index));
                assertTrue(recipe.matches(input, null), "id=" + id + " box=" + box);
                assertEquals(1, recipe.assemble(input, REGISTRIES).getCount());
                assertFalse(recipe.mirrored());
                RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
                try {
                    SERIALIZER.streamCodec().encode(buffer, recipe);
                    var copy = SERIALIZER.streamCodec().decode(buffer);
                    assertEquals(recipe.source(), copy.source());
                    assertEquals(recipe.pattern(), copy.pattern());
                    assertTrue(ItemStack.matches(recipe.result(), copy.result()));
                    assertTrue(copy.matches(input, null));
                } finally { buffer.release(); }
            }
        }
    }

    @Test void canonicalFilledOilBucketsReturnExactlyOneEmptyBucketAndPaidToolWithoutMutatingInputs() {
        var recipes = B03CustomGearboxRecipeProvider.recipes();
        for (int index = 0; index < 13; index++) {
            var recipe = parse(recipes.get("custom_gearbox_" + (24779 + index * 10)));
            for (String oil : List.of("lubricant", "seed_oil")) {
                var stacks = boxInputs(index, oil);
                var before = stacks.stream().map(ItemStack::copy).toList();
                CraftingInput input = input(stacks);
                boolean accepted = oil.equals("lubricant") || index < 5;
                assertEquals(accepted, recipe.matches(input, null));
                var remainders = recipe.getRemainingItems(input);
                int bucketSlot = index == 3 ? 4 : 2, toolSlot = index == 3 ? 1 : 0;
                if (accepted) {
                    assertTrue(remainders.get(bucketSlot).is(Items.BUCKET));
                    assertEquals(1, remainders.get(bucketSlot).getCount());
                    assertEquals(index == 3 ? 100 : 800,
                        ToolItemStateAdapter.read(remainders.get(toolSlot)).orElseThrow().damage());
                    for (int slot = 0; slot < remainders.size(); slot++) {
                        if (slot != bucketSlot && slot != toolSlot) assertTrue(remainders.get(slot).isEmpty());
                    }
                } else {
                    assertTrue(remainders.stream().allMatch(ItemStack::isEmpty));
                    assertTrue(recipe.assemble(input, REGISTRIES).isEmpty());
                }
                for (int slot = 0; slot < 9; slot++) assertTrue(ItemStack.matches(before.get(slot), stacks.get(slot)));
            }
            for (ItemStack invalid : List.of(new ItemStack(Items.BUCKET), new ItemStack(Items.WATER_BUCKET), part("seed_oil", "bottle"))) {
                var stacks = boxInputs(index, "lubricant");
                stacks.set(index == 3 ? 4 : 2, invalid);
                assertFalse(recipe.matches(input(stacks), null));
            }
        }
    }

    @Test void mediumAxlesRequireBothSourceLongSticksAndTwoIndependentlyPaidTools() {
        var recipes = B03CustomGearboxRecipeProvider.recipes();
        for (int index = 0; index < 13; index++) {
            var recipe = parse(recipes.get("medium_axle_" + (24771 + index * 10)));
            var stacks = axleInputs(index);
            var remaining = recipe.getRemainingItems(input(stacks));
            assertEquals(index == 3 ? 800 : 400, ToolItemStateAdapter.read(remaining.get(4)).orElseThrow().damage());
            assertEquals(400, ToolItemStateAdapter.read(remaining.get(8)).orElseThrow().damage());
            for (int slot : List.of(2, 6)) {
                var bad = new ArrayList<>(stacks); bad.set(slot, part(MATERIALS.get(index), "stick"));
                assertFalse(recipe.matches(input(bad), null));
            }
            for (int slot : List.of(4, 8)) {
                var bad = new ArrayList<>(stacks); bad.set(slot, new ItemStack(stacks.get(slot).getItem()));
                assertFalse(recipe.matches(input(bad), null));
                assertTrue(recipe.getRemainingItems(input(bad)).stream().allMatch(ItemStack::isEmpty));
            }
        }
    }

    @Test void steelUsesExactAnySteelGroupForBothCasingAndEachAxleStickWithoutTreatingAllAlloysAsEquivalent() {
        var recipes = B03CustomGearboxRecipeProvider.recipes();
        var box = parse(recipes.get("custom_gearbox_24829"));
        var axle = parse(recipes.get("medium_axle_24821"));
        for (String steel : List.of("steel", "knightmetal", "meteoric_steel", "iron", "tungstensteel")) {
            boolean accepted = !List.of("iron", "tungstensteel").contains(steel);
            var boxStacks = boxInputs(5, "lubricant"); boxStacks.set(4, part(steel, "casing_machine"));
            assertEquals(accepted, box.matches(input(boxStacks), null));
            for (int slot : List.of(2, 6)) {
                var stacks = axleInputs(5); stacks.set(slot, part(steel, "stick_long"));
                assertEquals(accepted, axle.matches(input(stacks), null));
            }
        }
    }

    @Test void assemblyAcceptsOnlyItsOwnAxleAndRejectsWrongMaterialOrFreeUnpaidTool() {
        var recipes = B03CustomGearboxRecipeProvider.recipes();
        for (int index = 0; index < 13; index++) {
            var recipe = parse(recipes.get("custom_gearbox_" + (24779 + index * 10)));
            // #485 / #456: the axle this recipe consumes is the transport lane's block, which is
            // now the only block registered for that legacy id. So the positive control is that
            // the assembled input matches, and the negative is a *foreign* axle: the next
            // material's, which has the same shape and a different identity.
            assertTrue(recipe.matches(input(boxInputs(index, "lubricant")), null),
                "the assembled gearbox input must match its own recipe: index " + index);
            var stacks = boxInputs(index, "lubricant");
            int axleSlot = index == 3 ? 3 : 1;
            stacks.set(axleSlot, item("gt6modern:transport/rotational_axle/" + (24771 + ((index + 1) % 13) * 10)));
            assertFalse(recipe.matches(input(stacks), null),
                "another material's axle must not be accepted: index " + index);
            stacks = boxInputs(index, "lubricant");
            int materialSlot = index == 3 ? 0 : 4;
            stacks.set(materialSlot, part("copper", index == 3 ? "plate" : "casing_machine"));
            assertFalse(recipe.matches(input(stacks), null));
            stacks = boxInputs(index, "lubricant"); int toolSlot = index == 3 ? 1 : 0;
            stacks.set(toolSlot, new ItemStack(stacks.get(toolSlot).getItem()));
            assertFalse(recipe.matches(input(stacks), null));
        }
    }

    @Test void providerWritesOnlyTwentySixDeclaredPathsAndRepeatsByteIdentically(@TempDir Path output) throws Exception {
        var provider = new B03CustomGearboxRecipeProvider(new PackOutput(output));
        provider.run(CachedOutput.NO_CACHE).join();
        Map<Path, byte[]> before = new LinkedHashMap<>();
        try (var files = Files.walk(output)) {
            for (Path path : files.filter(Files::isRegularFile).toList()) before.put(path, Files.readAllBytes(path));
        }
        assertEquals(26, before.size());
        for (String name : B03CustomGearboxRecipeProvider.recipes().keySet()) {
            assertTrue(before.containsKey(output.resolve("data/gt6modern/recipe/b03/" + name + ".json")));
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for (var file : before.entrySet()) assertArrayEquals(file.getValue(), Files.readAllBytes(file.getKey()));
    }

    private static SourceCraftingRecipe parse(JsonObject json) {
        return SERIALIZER.codec().codec().parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
    }
    private static ItemStack item(String id) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        assertNotNull(item, id); assertNotSame(Items.AIR, item, id); return new ItemStack(item);
    }
    private static ItemStack part(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }
    private static ItemStack tool(String kind) {
        var stack = item("gt6modern:standalone_tool_" + kind);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100_000, 0, 0, 0, 0, kind));
        return stack;
    }
    private static List<ItemStack> boxInputs(int index, String oil) {
        String material = MATERIALS.get(index);
        var axle = item("gt6modern:transport/rotational_axle/" + (24771 + index * 10));
        if (index == 3) return new ArrayList<>(List.of(part(material, "plate"), tool("saw"), part(material, "plate"),
            axle.copy(), item("gt6modern:" + oil + "_bucket"), axle.copy(), part(material, "plate"), axle.copy(), part(material, "plate")));
        return new ArrayList<>(List.of(tool("wrench"), axle.copy(), item("gt6modern:" + oil + "_bucket"),
            axle.copy(), part(material, "casing_machine"), axle.copy(), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));
    }
    private static List<ItemStack> axleInputs(int index) {
        var stick = part(MATERIALS.get(index), "stick_long");
        return new ArrayList<>(List.of(ItemStack.EMPTY, ItemStack.EMPTY, stick.copy(), ItemStack.EMPTY,
            tool(index == 3 ? "softhammer" : "hardhammer"), ItemStack.EMPTY, stick.copy(), ItemStack.EMPTY, tool("file")));
    }
    private static CraftingInput input(List<ItemStack> stacks) { return CraftingInput.of(3, 3, stacks); }
}
