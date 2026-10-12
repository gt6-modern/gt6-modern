// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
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
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Pinned source oracles independent of the provider's declared patterns. */
class ItemPipelineCraftingRecipeProviderTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer SERIALIZER = new SourceCraftingRecipe.Serializer();
    private record Expected(String result, List<String> pattern, String path, int line, String symbol) {}
    private static final Map<String, Expected> EXPECTED = Map.of(
        "platinum_medium_item_pipe", new Expected("gt6modern:transport/item_pipe/25202", List.of("PPP", "wzh"),
            "src/main/java/gregapi/tileentity/connectors/MultiTileEntityPipeItem.java", 77, "addItemPipes"),
        "segment", new Expected("gt6modern:longdistpipe_01", List.of("SPS", "PwP", "SPS"),
            "src/main/java/gregtech/loaders/a/Loader_Blocks.java", 181, "CR.shaped"),
        "endpoint", new Expected("gt6modern:machine/storage_item/10060", List.of("ZPZ", "PMP", "ZPZ"),
            "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 906, "aRegistry.add"));

    @Test void exactlyThreeUnmirroredSourceRecipesKeepCanonicalResultsAndProvenance() {
        Map<String, JsonObject> recipes = ItemPipelineCraftingRecipeProvider.recipes();
        assertEquals(EXPECTED.keySet(), recipes.keySet());
        EXPECTED.forEach((name, expected) -> {
            JsonObject json = recipes.get(name);
            assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(Set.of("id", "count"), json.getAsJsonObject("result").keySet());
            assertEquals(expected.result(), json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1, json.getAsJsonObject("result").get("count").getAsInt());
            SourceCraftingRecipe recipe = decode(json);
            assertEquals(expected.pattern(), recipe.pattern());
            assertEquals(provenance(expected), recipe.source());
        });
        assertEquals("gt6modern:transport/item_pipe/25102", ItemPipelineCraftingRecipeProvider.recipes()
            .get("segment").getAsJsonObject("key").getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("gt6modern:transport/item_pipe/25202", ItemPipelineCraftingRecipeProvider.recipes()
            .get("endpoint").getAsJsonObject("key").getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
    }

    @Test void recipesUseActualMaterialsAndKeepExactUnconsumedToolComponentsAndWear() {
        EXPECTED.forEach((name, expected) -> {
            SourceCraftingRecipe recipe = recipe(name);
            List<ItemStack> slots = grid(name), before = copies(slots);
            CraftingInput input = input(slots);
            assertTrue(recipe.matches(input, null), name);
            ItemStack output = recipe.assemble(input, REGISTRIES);
            assertEquals(expected.result(), id(output)); assertEquals(1, output.getCount());
            output.shrink(1);
            assertEquals(1, recipe.assemble(input, REGISTRIES).getCount());
            var remainders = recipe.getRemainingItems(input);
            for (int i = 0; i < input.size(); i++) {
                ItemStack original = input.getItem(i);
                var tool = ToolItemStateAdapter.read(original);
                if (tool.isPresent()) {
                    long wear = id(original).endsWith("wrench") ? 800 : id(original).endsWith("bending_cylinder") ? 100 : 400;
                    assertEquals(tool.orElseThrow().use(wear, true).orElseThrow(), ToolItemStateAdapter.read(remainders.get(i)).orElseThrow());
                    assertEquals(original.get(DataComponents.CUSTOM_NAME), remainders.get(i).get(DataComponents.CUSTOM_NAME));
                    assertEquals(1, remainders.get(i).getCount());
                } else assertTrue(remainders.get(i).isEmpty(), name + " material remainder");
            }
            for (int i = 0; i < slots.size(); i++) assertTrue(ItemStack.matches(before.get(i), slots.get(i)), "caller input changed");
        });
    }

    @Test void everyPinnedPlasticPlateIsAcceptedButWrongOrAbsentMaterialComponentsAreRejected() {
        var catalog = CompleteContentCatalog.loadDefault();
        for (String name : List.of("segment", "endpoint")) {
            SourceCraftingRecipe recipe = recipe(name);
            for (var profile : RuleMaterialProfiles.members("Plastic")) {
                if (!catalog.supports(profile.materialId(), "plate")) continue;
                var slots = grid(name);
                for (int slot : List.of(0, 2, 6, 8)) slots.set(slot, MaterialFormStacks.create(profile.materialId(), "plate", 1));
                assertTrue(recipe.matches(input(slots), null), profile.materialId().toString());
            }
        }
        EXPECTED.forEach((name, expected) -> {
            var valid = grid(name);
            for (int i = 0; i < valid.size(); i++) if (valid.get(i).has(Gt6DataComponents.MATERIAL_ID.get())) {
                var absent = copies(valid); absent.set(i, new ItemStack(valid.get(i).getItem())); rejected(recipe(name), absent);
                var wrong = copies(valid); wrong.get(i).set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:copper"); rejected(recipe(name), wrong);
            }
        });
    }

    @Test void rejectsMissingExtraMirroredUnusableToolsAndGenericOrWrongPipeInputs() {
        EXPECTED.forEach((name, expected) -> {
            SourceCraftingRecipe recipe = recipe(name);
            var valid = grid(name);
            for (int i = 0; i < 9; i++) {
                var changed = copies(valid); changed.set(i, valid.get(i).isEmpty() ? new ItemStack(Items.STICK) : ItemStack.EMPTY);
                rejected(recipe, changed);
                if (ToolItemStateAdapter.read(valid.get(i)).isPresent()) {
                    changed = copies(valid); changed.set(i, new ItemStack(valid.get(i).getItem())); rejected(recipe, changed);
                    changed = copies(valid); ToolItemStateAdapter.write(changed.get(i), new ToolItemState(1,
                        MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"), 100_000, 100_000, 0, 0, 0, "default"));
                    rejected(recipe, changed);
                }
            }
            // The endpoint and segment shapes are symmetric; only PPP/wzh has a distinct mirror.
            if (name.equals("platinum_medium_item_pipe")) {
                var mirror = copies(valid); mirror.set(3, valid.get(5)); mirror.set(5, valid.get(3)); rejected(recipe, mirror);
            } else {
                String material = name.equals("segment") ? "electrum" : "platinum";
                ItemStack generic = stack("gt6modern:form_pipe_medium");
                generic.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:" + material);
                for (ItemStack wrong : List.of(generic, stack("gt6modern:transport/item_pipe/25103"),
                        stack("gt6modern:transport/item_pipe/25203"), stack("gt6modern:transport/fluid_pipe/26202"),
                        stack(name.equals("segment") ? "gt6modern:transport/item_pipe/25202" : "gt6modern:transport/item_pipe/25102"))) {
                    var changed = copies(valid); changed.set(1, wrong); rejected(recipe, changed);
                }
            }
        });
        var wrongCasing = grid("endpoint"); wrongCasing.set(4, form("casing_machine_double", "platinum"));
        rejected(recipe("endpoint"), wrongCasing);
    }

    @Test void jsonAndNetworkRoundTripsPreserveExecutableBindingsAndProvenance() {
        EXPECTED.forEach((name, expected) -> {
            SourceCraftingRecipe original = recipe(name);
            SourceCraftingRecipe jsonCopy = decode(SERIALIZER.codec().codec().encodeStart(
                REGISTRIES.createSerializationContext(JsonOps.INSTANCE), original).getOrThrow().getAsJsonObject());
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
            try {
                SERIALIZER.streamCodec().encode(buffer, jsonCopy);
                SourceCraftingRecipe copy = SERIALIZER.streamCodec().decode(buffer);
                assertEquals(expected.pattern(), copy.pattern()); assertFalse(copy.mirrored());
                assertEquals(provenance(expected), copy.source()); assertTrue(copy.matches(input(grid(name)), null));
                assertEquals(expected.result(), id(copy.getResultItem(REGISTRIES))); assertEquals(0, buffer.readableBytes());
            } finally { buffer.release(); }
        });
    }

    private static List<ItemStack> grid(String name) {
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < 9; i++) slots.add(ItemStack.EMPTY);
        List<String> pattern = EXPECTED.get(name).pattern();
        for (int y = 0; y < pattern.size(); y++) for (int x = 0; x < pattern.get(y).length(); x++) {
            ItemStack value = switch (pattern.get(y).charAt(x)) {
                case 'h' -> tool("hardhammer"); case 'w' -> tool("wrench"); case 'z' -> tool("bending_cylinder");
                case 'S', 'Z' -> form("plate", "plastic");
                case 'M' -> form("casing_machine", "platinum");
                case 'P' -> name.equals("platinum_medium_item_pipe") ? form("plate_curved", "platinum")
                    : stack(name.equals("segment") ? "gt6modern:transport/item_pipe/25102" : "gt6modern:transport/item_pipe/25202");
                default -> throw new IllegalArgumentException("Unknown source pattern");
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
    private static SourceCraftingRecipe decode(JsonObject json) { return SERIALIZER.codec().codec().parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow(); }
    private static SourceCraftingRecipe recipe(String name) { return decode(ItemPipelineCraftingRecipeProvider.recipes().get(name)); }
    private static CraftingInput input(List<ItemStack> stacks) { return CraftingInput.of(3, 3, stacks); }
    private static List<ItemStack> copies(List<ItemStack> stacks) { return new ArrayList<>(stacks.stream().map(ItemStack::copy).toList()); }
    private static void rejected(SourceCraftingRecipe recipe, List<ItemStack> stacks) { assertFalse(recipe.matches(input(stacks), null)); assertTrue(recipe.assemble(input(stacks), REGISTRIES).isEmpty()); }
    private static String id(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(); }
    private static ItemStack stack(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))); }
    private static ItemStack form(String form, String material) { return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1); }
    private static ItemStack tool(String role) {
        ItemStack stack = stack("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, 5_000, 0, 0, 0, "default"));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Item pipeline " + role));
        return stack;
    }
}
