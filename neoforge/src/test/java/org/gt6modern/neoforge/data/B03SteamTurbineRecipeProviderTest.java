// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03SteamTurbineRecipeProviderTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer SERIALIZER = new SourceCraftingRecipe.Serializer();
    private static final String SOURCE = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String HASH = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    // Independently transcribed from pinned Loader_MultiTileEntities:794–811 and MT.DATA.Kinetic_T:3690.
    private static final List<Fixture> FIXTURES = List.of(
        new Fixture(1512, "bronze", "bronze", 48, 16, 794),
        new Fixture(1515, "bronze", "brass", 72, 24, 795),
        new Fixture(1518, "bronze", "invar", 96, 32, 796),
        new Fixture(1522, "ANY.Steel", "ANY.Steel", 192, 64, 798),
        new Fixture(1525, "ANY.Steel", "chromium", 288, 96, 799),
        new Fixture(1527, "ANY.Steel", "ironwood", 384, 128, 800),
        new Fixture(1528, "ANY.Steel", "steeleaf", 384, 128, 801),
        new Fixture(1529, "ANY.Steel", "thaumium", 384, 128, 802),
        new Fixture(1530, "titanium", "titanium", 768, 256, 804),
        new Fixture(1531, "titanium", "fiery_steel", 768, 256, 805),
        new Fixture(1535, "titanium", "aluminium", 1152, 384, 806),
        new Fixture(1538, "titanium", "magnalium", 1536, 512, 807),
        new Fixture(1540, "tungstensteel", "void_metal", 2304, 768, 809),
        new Fixture(1545, "tungstensteel", "trinitanium", 3072, 1024, 810),
        new Fixture(1548, "tungstensteel", "graphene", 6144, 2048, 811));
    // ANY.java:120, not the generator's equivalence-group implementation.
    private static final Set<String> STEELS = Set.of("steel", "knightmetal", "meteoric_steel");
    private static final Map<Integer, String> MATERIAL_SLOTS = Map.of(
        0, "rotor", 2, "rotor", 3, "gear_gt", 4, "stick_long",
        5, "gear_gt", 6, "rotor", 7, "casing_machine_double", 8, "rotor");

    @Test void allFifteenSourceRowsRetainExactIngredientsShapeIdentityAndEnergyNumbers() {
        var recipes = B03SteamTurbineRecipeProvider.recipes();
        assertEquals(FIXTURES.stream().map(Fixture::name).collect(Collectors.toSet()), recipes.keySet());
        var catalog = MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.legacyClass().equals("MultiTileEntityTurbineSteam"))
            .collect(Collectors.toMap(entry -> entry.legacyId(), entry -> entry));
        assertEquals(FIXTURES.stream().map(Fixture::id).collect(Collectors.toSet()), catalog.keySet());
        for (Fixture fixture : FIXTURES) {
            var entry = catalog.get(fixture.id());
            assertEquals(fixture.resultId(), entry.id().toString());
            assertEquals("gt6modern:" + representative(fixture.chassis()), entry.materialId());
            assertEquals(fixture.input(), entry.input(), fixture.name());
            assertEquals(Long.toString(fixture.output()), entry.output(), fixture.name());
            assertEquals(SOURCE, entry.sourcePath());
            assertEquals(fixture.line(), entry.sourceLine());

            JsonObject recipe = recipes.get(fixture.name());
            assertEquals("gt6modern:source_crafting", recipe.get("type").getAsString());
            assertFalse(recipe.get("mirrored").getAsBoolean());
            assertEquals(List.of("TwT", "GSG", "TMT"), recipe.getAsJsonArray("pattern")
                .asList().stream().map(JsonElement::getAsString).toList());
            JsonObject key = recipe.getAsJsonObject("key");
            assertEquals(Set.of("T", "w", "G", "S", "M"), key.keySet());
            assertMaterialInput(key.getAsJsonObject("T"), "rotor", fixture.rotor());
            assertMaterialInput(key.getAsJsonObject("S"), "stick_long", fixture.chassis());
            assertMaterialInput(key.getAsJsonObject("G"), "gear_gt", fixture.chassis());
            assertMaterialInput(key.getAsJsonObject("M"), "casing_machine_double", fixture.chassis());
            assertEquals(Set.of("tool"), key.getAsJsonObject("w").keySet());
            assertEquals("craftingToolWrench", key.getAsJsonObject("w").get("tool").getAsString());
            assertEquals(fixture.resultId(), recipe.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
            assertEquals(Map.of("legacyPath", SOURCE, "legacyLines", Integer.toString(fixture.line()),
                "legacySymbol", "aRegistry.add", "sourceEntryKey", "source/" + SOURCE + "#L"
                    + fixture.line() + "#aRegistry.add@" + HASH), parse(recipe).source());
        }
    }

    @Test void everyRecipeRoundTripsThroughNativeJsonAndNetworkCodecs() {
        var recipes = B03SteamTurbineRecipeProvider.recipes();
        for (Fixture fixture : FIXTURES) {
            SourceCraftingRecipe recipe = parse(recipes.get(fixture.name()));
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
            try {
                SERIALIZER.streamCodec().encode(buffer, recipe);
                SourceCraftingRecipe copy = SERIALIZER.streamCodec().decode(buffer);
                assertEquals(recipe.pattern(), copy.pattern());
                assertEquals(recipe.mirrored(), copy.mirrored());
                assertEquals(recipe.source(), copy.source());
                assertTrue(ItemStack.matches(recipe.result(), copy.result()));
                assertTrue(copy.matches(input(slots(fixture, wrench(5_000))), null));
                assertEquals("craftingToolWrench", copy.key().get("w").tool().orElseThrow());
                assertFalse(copy.matches(input(replace(slots(fixture, wrench(5_000)), 1,
                    new ItemStack(Items.STICK))), null));
            } finally {
                buffer.release();
            }
        }
    }

    @Test void simulationDoesNotSpendInputsAndEachCraftReturnsExactlyOnePaidWrench() {
        var recipes = B03SteamTurbineRecipeProvider.recipes();
        for (Fixture fixture : FIXTURES) {
            SourceCraftingRecipe recipe = parse(recipes.get(fixture.name()));
            var slots = slots(fixture, wrench(5_000));
            MATERIAL_SLOTS.keySet().forEach(slot -> slots.get(slot).setCount(2));
            slots.get(1).set(DataComponents.CUSTOM_NAME, Component.literal("turbine wrench"));
            var before = slots.stream().map(ItemStack::copy).toList();
            CraftingInput input = input(slots);
            for (int attempt = 0; attempt < 2; attempt++) {
                assertTrue(recipe.matches(input, null), fixture.name());
                ItemStack result = recipe.assemble(input, REGISTRIES);
                assertEquals(fixture.resultId(), BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
                assertEquals(1, result.getCount());
                assertTrue(recipe.canCraftInDimensions(3, 3));
                assertFalse(recipe.canCraftInDimensions(2, 3));
                assertFalse(recipe.canCraftInDimensions(3, 2));
                var remaining = recipe.getRemainingItems(input);
                assertEquals(9, remaining.size());
                for (int slot = 0; slot < 9; slot++) {
                    if (slot != 1) assertTrue(remaining.get(slot).isEmpty(), fixture.name() + " slot " + slot);
                    assertTrue(ItemStack.matches(before.get(slot), input.getItem(slot)), "mutated input " + slot);
                }
                ItemStack paidWrench = remaining.get(1);
                assertEquals(1, paidWrench.getCount());
                assertEquals("gt6modern:standalone_tool_wrench", BuiltInRegistries.ITEM.getKey(paidWrench.getItem()).toString());
                assertEquals(state(5_800), ToolItemStateAdapter.read(paidWrench).orElseThrow());
                assertEquals("turbine wrench", paidWrench.get(DataComponents.CUSTOM_NAME).getString());
                var secondInput = input(replace(slots, 1, paidWrench));
                assertTrue(recipe.matches(secondInput, null));
                assertEquals(state(6_600), ToolItemStateAdapter.read(recipe.getRemainingItems(secondInput).get(1)).orElseThrow());
                assertEquals(state(5_800), ToolItemStateAdapter.read(paidWrench).orElseThrow());
            }
        }
    }

    @Test void everyMaterialPositionRequiresItsExactFormAndMaterialComponent() {
        var recipes = B03SteamTurbineRecipeProvider.recipes();
        for (Fixture fixture : FIXTURES) {
            SourceCraftingRecipe recipe = parse(recipes.get(fixture.name()));
            var slots = slots(fixture, wrench(5_000));
            for (var slot : MATERIAL_SLOTS.entrySet()) {
                ItemStack valid = slots.get(slot.getKey());
                assertRejected(recipe, replace(slots, slot.getKey(), ItemStack.EMPTY));
                assertRejected(recipe, replace(slots, slot.getKey(), new ItemStack(valid.getItem())));
                assertRejected(recipe, replace(slots, slot.getKey(), part("copper", slot.getValue())));
                String material = MaterialFormStacks.material(valid).value().path();
                assertRejected(recipe, replace(slots, slot.getKey(), part(material, "plate")));
            }
            var displaced = new ArrayList<>(slots);
            displaced.set(1, slots.get(4));
            displaced.set(4, slots.get(1));
            assertRejected(recipe, displaced);
        }
    }

    @Test void allSteelEquivalentsWorkIndependentlyInEverySteelChassisAndRotorPosition() {
        var recipes = B03SteamTurbineRecipeProvider.recipes();
        for (Fixture fixture : FIXTURES) {
            if (!fixture.chassis().equals("ANY.Steel")) continue;
            SourceCraftingRecipe recipe = parse(recipes.get(fixture.name()));
            var slots = slots(fixture, wrench(5_000));
            for (var slot : MATERIAL_SLOTS.entrySet()) {
                if (slot.getValue().equals("rotor") && fixture.id() != 1522) continue;
                for (String steel : STEELS) {
                    assertTrue(recipe.matches(input(replace(slots, slot.getKey(), part(steel, slot.getValue()))), null),
                        fixture.name() + " slot " + slot.getKey() + " must accept " + steel);
                }
                assertRejected(recipe, replace(slots, slot.getKey(), part("iron", slot.getValue())));
                // Being another steel alloy is insufficient: the exact ANY.Steel group is authoritative.
                assertRejected(recipe, replace(slots, slot.getKey(), part("tungstensteel", slot.getValue())));
            }
            var mixed = new ArrayList<>(slots);
            mixed.set(3, part("knightmetal", "gear_gt"));
            mixed.set(4, part("meteoric_steel", "stick_long"));
            mixed.set(7, part("knightmetal", "casing_machine_double"));
            if (fixture.id() == 1522) mixed.set(0, part("meteoric_steel", "rotor"));
            assertTrue(recipe.matches(input(mixed), null), fixture.name() + " mixed equivalent materials");
        }
    }

    @Test void unpaidBrokenElectricWrongModeAndImpersonatedToolsCannotCraft() {
        ItemStack wrongItem = new ItemStack(Items.STICK);
        ToolItemStateAdapter.write(wrongItem, state(0));
        ItemStack wrongMode = wrench(0);
        ToolItemStateAdapter.write(wrongMode, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("steel"), 100_000, 0, 0, 0, 0, "screwdriver"));
        ItemStack electric = wrench(0);
        ToolItemStateAdapter.write(electric, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("steel"), 100_000, 0, 10_000, 10_000, 32, "wrench"));
        ItemStack unresolved = wrench(0);
        ToolItemStateAdapter.write(unresolved, new ToolItemState(1, MaterialId.gt6Modern("missing_turbine_test_material"),
            MaterialId.gt6Modern("steel"), 100_000, 0, 0, 0, 0, "wrench"));
        var invalidTools = List.of(ItemStack.EMPTY, new ItemStack(Items.STICK), wrongItem,
            realItem("gt6modern:standalone_tool_wrench"), wrench(100_000), electric, wrongMode, unresolved);
        var recipes = B03SteamTurbineRecipeProvider.recipes();
        for (Fixture fixture : FIXTURES) {
            SourceCraftingRecipe recipe = parse(recipes.get(fixture.name()));
            for (ItemStack invalid : invalidTools) assertRejected(recipe, slots(fixture, invalid));
        }
    }

    @Test void lastPaidCraftBreaksTheWrenchIntoItsOwnMaterialScrapWithoutReturningAFreeTool() {
        var recipes = B03SteamTurbineRecipeProvider.recipes();
        for (Fixture fixture : FIXTURES) {
            SourceCraftingRecipe recipe = parse(recipes.get(fixture.name()));
            for (long damage : List.of(99_200L, 99_999L)) {
                ItemStack wrench = wrench(damage);
                CraftingInput input = input(slots(fixture, wrench));
                assertTrue(recipe.matches(input, null));
                assertFalse(recipe.assemble(input, REGISTRIES).isEmpty());
                var remaining = recipe.getRemainingItems(input);
                ItemStack scrap = remaining.get(1);
                assertEquals("gt6modern:form_scrap_gt", BuiltInRegistries.ITEM.getKey(scrap.getItem()).toString());
                assertEquals("gt6modern:steel", scrap.get(Gt6DataComponents.MATERIAL_ID.get()));
                assertTrue(scrap.getCount() >= 1 && scrap.getCount() <= 17);
                assertTrue(ToolItemStateAdapter.read(scrap).isEmpty());
                for (int slot : MATERIAL_SLOTS.keySet()) assertTrue(remaining.get(slot).isEmpty());
                assertEquals(state(damage), ToolItemStateAdapter.read(wrench).orElseThrow());
                assertRejected(recipe, slots(fixture, scrap));
            }
        }
    }

    @Test void datagenWritesOnlyFifteenRecipesAndItsSecondRunIsByteStable(@TempDir Path output) throws Exception {
        var provider = new B03SteamTurbineRecipeProvider(new PackOutput(output));
        provider.run(CachedOutput.NO_CACHE).join();
        Map<Path, byte[]> before = new LinkedHashMap<>();
        try (var files = Files.walk(output)) {
            for (Path path : files.filter(Files::isRegularFile).sorted().toList()) before.put(path, Files.readAllBytes(path));
        }
        assertEquals(FIXTURES.stream().map(fixture -> output.resolve("data/gt6modern/recipe/b03/"
            + fixture.name() + ".json")).collect(Collectors.toSet()), before.keySet());
        var expected = B03SteamTurbineRecipeProvider.recipes();
        for (Fixture fixture : FIXTURES) {
            assertEquals(expected.get(fixture.name()), JsonParser.parseString(Files.readString(output.resolve(
                "data/gt6modern/recipe/b03/" + fixture.name() + ".json"))));
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for (var file : before.entrySet()) assertArrayEquals(file.getValue(), Files.readAllBytes(file.getKey()));
        try (var files = Files.walk(output)) {
            assertEquals(15, files.filter(Files::isRegularFile).count());
        }
    }

    private static void assertMaterialInput(JsonObject binding, String form, String material) {
        assertEquals(Set.of("ingredient"), binding.keySet());
        JsonElement ingredient = binding.get("ingredient");
        List<JsonElement> alternatives = ingredient.isJsonArray() ? ingredient.getAsJsonArray().asList() : List.of(ingredient);
        Set<String> actual = new HashSet<>();
        for (JsonElement alternative : alternatives) {
            JsonObject value = alternative.getAsJsonObject();
            assertEquals(Set.of("type", "items", "components"), value.keySet());
            assertEquals("neoforge:components", value.get("type").getAsString());
            assertEquals("gt6modern:form_" + form, value.get("items").getAsString());
            JsonObject components = value.getAsJsonObject("components");
            assertEquals(Set.of("gt6modern:material_id"), components.keySet());
            assertTrue(actual.add(components.get("gt6modern:material_id").getAsString()), "duplicate alternative");
        }
        Set<String> expected = material.equals("ANY.Steel") ? STEELS : Set.of(material);
        assertEquals(expected.stream().map(name -> "gt6modern:" + name).collect(Collectors.toSet()), actual);
    }

    private static SourceCraftingRecipe parse(JsonObject json) {
        return SERIALIZER.codec().codec().parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
    }
    private static ItemStack realItem(String id) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        assertNotNull(item, id);
        assertNotSame(Items.AIR, item, id);
        return new ItemStack(item);
    }
    private static ItemStack part(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }
    private static String representative(String material) { return material.equals("ANY.Steel") ? "steel" : material; }
    private static ToolItemState state(long damage) {
        return new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100_000, damage, 0, 0, 0, "wrench");
    }
    private static ItemStack wrench(long damage) {
        ItemStack stack = realItem("gt6modern:standalone_tool_wrench");
        ToolItemStateAdapter.write(stack, state(damage));
        return stack;
    }
    private static List<ItemStack> slots(Fixture fixture, ItemStack wrench) {
        String rotor = representative(fixture.rotor()), chassis = representative(fixture.chassis());
        return new ArrayList<>(List.of(
            part(rotor, "rotor"), wrench, part(rotor, "rotor"),
            part(chassis, "gear_gt"), part(chassis, "stick_long"), part(chassis, "gear_gt"),
            part(rotor, "rotor"), part(chassis, "casing_machine_double"), part(rotor, "rotor")));
    }
    private static List<ItemStack> replace(List<ItemStack> input, int slot, ItemStack stack) {
        var result = new ArrayList<>(input);
        result.set(slot, stack);
        return result;
    }
    private static CraftingInput input(List<ItemStack> slots) { return CraftingInput.of(3, 3, slots); }
    private static void assertRejected(SourceCraftingRecipe recipe, List<ItemStack> slots) {
        var before = slots.stream().map(ItemStack::copy).toList();
        CraftingInput input = input(slots);
        assertFalse(recipe.matches(input, null));
        assertTrue(recipe.assemble(input, REGISTRIES).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for (int slot = 0; slot < slots.size(); slot++) assertTrue(ItemStack.matches(before.get(slot), slots.get(slot)));
    }
    private record Fixture(int id, String chassis, String rotor, long input, long output, int line) {
        String name() { return "steam_turbine_" + id; }
        String resultId() { return "gt6modern:machine/energy_converter/" + id; }
    }
}
