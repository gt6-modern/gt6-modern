// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.recipe.SourceShapelessRecipe;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SensorCraftingRecipeProviderTest {
    private static final String LEGACY = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String COMMIT = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final ItemStackRecipeAdapter ADAPTER = new ItemStackRecipeAdapter();

    // Independent transcription of the pinned source, not the provider's own row table.
    // Counts list actual occupied cells; unused R/G/B/C source key declarations are not costs.
    private static final List<Row> ROWS = List.of(
        new Row("thermometer", 31000, 1979, "WRW/RXR/WPW", "W4 R3 X1 P1",
            "gt6modern:standalone_multi_item_random_tools_10000", "IL.Thermometer_Quicksilver", "", ""),
        new Row("luminometer", 31002, 1980, "WGW/YXY/WPW", "W4 G1 Y2 X1 P1",
            "silicon/plate", "OP.plate.dat(ANY.Si)", "copper/wire_fine", "OP.wireFine.dat(ANY.Cu)"),
        new Row("chronometer", 31003, 1981, "WGW/GXG/WPW", "W4 G3 X1 P1",
            "minecraft:clock", "Items.clock", "", ""),
        new Row("gibblometer", 31001, 1982, "WPW/BXB/WPW", "W4 P2 B2 X1",
            "quartzite/gem", "OP.gem.dat(ANY.SiO2)", "", ""),
        new Row("kilogibblometer", 31023, 1983, "WPW/BXB/WPW", "W4 P2 B2 X1",
            "minecraft:diamond", "OP.gem.dat(ANY.Diamond)", "", ""),
        new Row("itemometer", 31004, 1984, "WYW/BXB/WPW", "W4 Y1 B2 X1 P1",
            "minecraft:light_weighted_pressure_plate", "OD.pressurePlateGold", "minecraft:chest", "OD.craftingChest"),
        new Row("stackometer", 31005, 1985, "WYW/BXB/WPW", "W4 Y1 B2 X1 P1",
            "minecraft:heavy_weighted_pressure_plate", "OD.pressurePlateIron", "minecraft:chest", "OD.craftingChest"),
        new Row("fluidometer", 31006, 1986, "WYW/BXB/WPW", "W4 Y1 B2 X1 P1",
            "minecraft:stone_pressure_plate", "OD.pressurePlateStone", "minecraft:bucket", "Items.bucket"),
        new Row("bucketometer", 31007, 1987, "WYW/BXB/WPW", "W4 Y1 B2 X1 P1",
            "minecraft:light_weighted_pressure_plate", "OD.pressurePlateGold", "minecraft:bucket", "Items.bucket"),
        new Row("kilobucketometer", 31022, 1988, "WYW/BXB/WPW", "W4 Y1 B2 X1 P1",
            "minecraft:heavy_weighted_pressure_plate", "OD.pressurePlateIron", "minecraft:bucket", "Items.bucket"),
        new Row("lightweightometer", 31010, 1989, "WPW/BXB/WPW", "W4 P2 B2 X1",
            "minecraft:oak_pressure_plate", "OD.pressurePlateWood", "", ""),
        new Row("mediumweightometer", 31011, 1990, "WPW/BXB/WPW", "W4 P2 B2 X1",
            "minecraft:stone_pressure_plate", "OD.pressurePlateStone", "", ""),
        new Row("heavyweightometer", 31012, 1991, "WPW/BXB/WPW", "W4 P2 B2 X1",
            "minecraft:light_weighted_pressure_plate", "OD.pressurePlateGold", "", ""),
        new Row("superheavyweightometer", 31013, 1992, "WPW/BXB/WPW", "W4 P2 B2 X1",
            "minecraft:heavy_weighted_pressure_plate", "OD.pressurePlateIron", "", ""),
        new Row("tpsmeter", 31016, 1993, "WGW/XXX/WPW", "W4 G1 X3 P1",
            "minecraft:clock", "Items.clock", "", ""),
        new Row("playercounter", 31017, 1994, "WGW/CXC/WPW", "W4 G1 C2 X1 P1",
            "minecraft:stone_pressure_plate", "OD.pressurePlateStone", "", ""),
        new Row("progressmeter", 31018, 1995, "WGW/CXC/WPW", "W4 G1 C2 X1 P1",
            "brass/gear_gt_small", "OP.gearGtSmall.dat(MT.Brass)", "", ""),
        new Row("electrometer", 31015, 1997, "WGW/YXY/WPW", "W4 G1 Y2 X1 P1",
            "gt6modern:standalone_multi_item_random_tools_10003", "IL.Electro_Meter", "copper/wire_gt01", "OP.wireGt01.dat(ANY.Cu)"),
        new Row("laserometer", 31021, 1999, "WGW/YXY/WPW", "W4 G1 Y2 X1 P1",
            "gt6modern:standalone_multi_item_technological_12141", "IL.SENSORS[1]", "copper/wire_fine", "OP.wireFine.dat(ANY.Cu)")
    );

    @Test void nineteenPinnedRowsPreserveExactCostsIdentityAndProvenance() throws Exception {
        var recipes = SensorCraftingRecipeProvider.recipes();
        Set<String> names = new HashSet<>();
        ROWS.forEach(row -> { names.add(row.name()); names.add(row.name() + "_reset"); });
        assertEquals(19, ROWS.size());
        assertEquals(38, recipes.size());
        assertEquals(names, recipes.keySet());
        var sourceLines = Files.readAllLines(repoRoot().resolve("legacy-reference/" + LEGACY));
        for (Row row : ROWS) {
            var assembly = recipes.get(row.name());
            assertEquals("gt6modern:source_crafting", assembly.get("type").getAsString(), row.name());
            assertFalse(assembly.get("mirrored").getAsBoolean(), row.name());
            var pattern = assembly.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList();
            assertEquals(List.of(row.pattern().split("/")), pattern, row.name());
            var counts = new HashMap<String, Long>();
            pattern.forEach(line -> line.chars().forEach(symbol -> counts.merge(Character.toString((char) symbol), 1L, Long::sum)));
            var expectedCounts = new HashMap<String, Long>();
            for (String cost : row.costs().split(" ")) expectedCounts.put(cost.substring(0, 1), Long.parseLong(cost.substring(1)));
            assertEquals(expectedCounts, counts, row.name());
            assertEquals(9, counts.values().stream().mapToLong(Long::longValue).sum(), row.name());
            assertEquals(expectedCounts.keySet(), assembly.getAsJsonObject("key").keySet(), row.name());
            for (var binding : assembly.getAsJsonObject("key").asMap().values())
                assertEquals(Set.of("ingredient"), binding.getAsJsonObject().keySet(), "consumed part, never a durability tool: " + row.name());
            for (String[] binding : List.of(new String[] {"W", "red_alloy", "wire_fine"},
                    new String[] {"P", "tin_alloy", "plate_double"}, new String[] {"B", "tin_alloy", "bolt"})) {
                if (expectedCounts.containsKey(binding[0])) assertTrue(atomMatchesDescriptor(
                    ingredientJson(row.name(), binding[0]).getAsJsonObject(), resolve(binding[1], binding[2], 1)), row.name());
            }
            if (expectedCounts.containsKey("G")) assertEquals(JsonParser.parseString("{\"tag\":\"c:glass_blocks/colorless\"}"), ingredientJson(row.name(), "G"));
            if (expectedCounts.containsKey("R")) assertItemBinding(row.name(), "R", "minecraft:redstone");
            if (expectedCounts.containsKey("C")) assertItemBinding(row.name(), "C", "minecraft:comparator");
            if (row.center().contains(":") && !Set.of("kilogibblometer", "lightweightometer").contains(row.name()))
                assertItemBinding(row.name(), "X", row.center());
            if (row.side().equals("minecraft:bucket")) assertItemBinding(row.name(), "Y", row.side());
            var reset = recipes.get(row.name() + "_reset");
            assertEquals("gt6modern:source_shapeless", reset.get("type").getAsString());
            assertEquals(1, reset.getAsJsonArray("ingredients").size());
            assertEquals(row.sensor(), reset.getAsJsonArray("ingredients").get(0).getAsJsonObject()
                .getAsJsonObject("ingredient").get("item").getAsString());
            for (var recipe : List.of(assembly, reset)) {
                assertEquals(Set.of("id", "count"), recipe.getAsJsonObject("result").keySet());
                assertEquals(row.sensor(), recipe.getAsJsonObject("result").get("id").getAsString());
                assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
                String symbol = recipe == assembly ? "aRegistry.add" : "CR.shapeless";
                var provenance = recipe.getAsJsonObject("source");
                assertEquals(Set.of("legacyPath", "legacyLines", "legacySymbol", "sourceEntryKey"), provenance.keySet());
                assertEquals(LEGACY, provenance.get("legacyPath").getAsString());
                assertEquals(Integer.toString(row.line()), provenance.get("legacyLines").getAsString());
                assertEquals(symbol, provenance.get("legacySymbol").getAsString());
                assertEquals("source/" + LEGACY + "#L" + row.line() + "#" + symbol + "@" + COMMIT,
                    provenance.get("sourceEntryKey").getAsString());
            }
            String line = sourceLines.get(row.line() - 1);
            for (String literal : List.of(Integer.toString(row.id()), "\"" + row.pattern().replace("/", "\", \"") + "\"",
                    "OP.wireFine.dat(MT.RedAlloy)", "OP.plateDouble.dat(MT.TinAlloy)", row.centerSource(),
                    row.sideSource(), "CR.shapeless(aRegistry.getItem(), CR.DEF_NCC, new Object[] {aRegistry.getItem()})"))
                assertTrue(line.contains(literal), row.name() + ": " + literal);
        }
    }

    @Test void costlyMaterialIngredientsRejectCheaperFormsAndWrongMaterialComponents() {
        for (String[] binding : List.of(
                new String[] {"thermometer", "W", "red_alloy", "wire_fine", "wire_gt01"},
                new String[] {"thermometer", "P", "tin_alloy", "plate_double", "plate"},
                new String[] {"gibblometer", "B", "tin_alloy", "bolt", "nugget"},
                new String[] {"progressmeter", "X", "brass", "gear_gt_small", "gear_gt"})) {
            var json = ingredientJson(binding[0], binding[1]);
            assertEquals("neoforge:components", json.getAsJsonObject().get("type").getAsString());
            assertEquals("gt6modern:form_" + binding[3], json.getAsJsonObject().get("items").getAsString());
            assertEquals("gt6modern:" + binding[2], json.getAsJsonObject().getAsJsonObject("components")
                .get("gt6modern:material_id").getAsString());
            var actual = decodeIngredient(json);
            assertTrue(actual.test(form(binding[2], binding[3])));
            assertFalse(actual.test(form("iron", binding[3])));
            assertFalse(actual.test(form(binding[2], binding[4])));
            assertFalse(actual.test(new ItemStack(form(binding[2], binding[3]).getItem())), "bare generic form must not match");
        }
    }

    @Test void everyResolvedAnyAlternativeUsesItsRealVanillaNativeOrComponentStack() {
        for (String[] binding : List.of(
                new String[] {"luminometer", "X", "Si", "plate"},
                new String[] {"luminometer", "Y", "Cu", "wire_fine"},
                new String[] {"laserometer", "Y", "Cu", "wire_fine"},
                new String[] {"electrometer", "Y", "Cu", "wire_gt01"},
                new String[] {"gibblometer", "X", "SiO2", "gem"},
                new String[] {"kilogibblometer", "X", "Diamond", "gem"})) {
            var expected = RuleMaterialProfiles.members(binding[2]).stream()
                .map(profile -> CatalogRecipeFormResolver.resolve(profile.materialId(), binding[3], 1))
                .flatMap(java.util.Optional::stream).distinct().toList();
            assertFalse(expected.isEmpty(), binding[2]);
            var encoded = ingredientJson(binding[0], binding[1]).getAsJsonArray();
            assertEquals(expected.size(), encoded.size(), binding[0] + "/" + binding[1]);
            var actual = decodeIngredient(encoded);
            for (RecipeItemStack resolved : expected) {
                ItemStack stack = ADAPTER.toMinecraftOutput(resolved, REGISTRIES);
                assertFalse(stack.isEmpty(), resolved.toString());
                assertTrue(actual.test(stack), binding[0] + " rejects " + resolved);
                assertTrue(encoded.asList().stream().anyMatch(atom -> atomMatchesDescriptor(atom.getAsJsonObject(), resolved)),
                    "each alternative must constrain the actual resolved identity/components: " + resolved);
            }
        }
        var diamond = ingredient("kilogibblometer", "X");
        assertTrue(diamond.test(new ItemStack(Items.DIAMOND)));
        assertTrue(diamond.test(supplied("diamantine/gem")));
        assertFalse(diamond.test(new ItemStack(Items.DIAMOND_BLOCK)));
        assertFalse(diamond.test(new ItemStack(Items.EMERALD)));
        assertFalse(diamond.test(form("diamond", "dust")));
        var silica = ingredient("gibblometer", "X");
        assertTrue(silica.test(supplied("quartzite/gem")));
        for (Item wrong : List.of(Items.SAND, Items.RED_SAND, Items.GLASS, Items.GLASS_PANE))
            assertFalse(silica.test(new ItemStack(wrong)), wrong.toString());
        assertFalse(silica.test(form("quartzite", "dust")));
        assertFalse(ingredient("luminometer", "X").test(form("silicon", "dust")));
        for (String material : List.of("copper", "annealed_copper")) {
            ItemStack nativeWire = supplied(material + "/wire_gt01");
            assertTrue(id(nativeWire).startsWith("gt6modern:transport/electric_wire/"), id(nativeWire));
            assertTrue(ingredient("electrometer", "Y").test(nativeWire));
            ItemStack genericWire = supplied("gt6modern:form_wire_gt01");
            genericWire.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:" + material);
            assertFalse(ingredient("electrometer", "Y").test(genericWire), "generic form is not the native wire target");
            assertFalse(ingredient("electrometer", "Y").test(form(material, "wire_fine")));
            for (String name : List.of("luminometer", "laserometer")) {
                assertTrue(ingredient(name, "Y").test(form(material, "wire_fine")));
                assertFalse(ingredient(name, "Y").test(nativeWire));
            }
        }
    }

    @Test void glassPressurePlateAndChestBindingsRetainTheirSourceDistinctions() {
        withSourceTags(() -> {
            for (Row row : ROWS) {
                if (row.pattern().contains("G")) {
                    assertEquals("c:glass_blocks/colorless", ingredientJson(row.name(), "G").getAsJsonObject().get("tag").getAsString());
                    var glass = ingredient(row.name(), "G");
                    assertTrue(glass.test(new ItemStack(Items.GLASS)));
                    for (Item wrong : List.of(Items.GLASS_PANE, Items.WHITE_STAINED_GLASS, Items.TINTED_GLASS))
                        assertFalse(glass.test(new ItemStack(wrong)), row.name() + ": " + wrong);
                }
                if (row.centerSource().startsWith("OD.pressurePlate")) {
                    var plate = ingredient(row.name(), "X");
                    assertTrue(plate.test(supplied(row.center())), row.name());
                    for (Item wrong : List.of(Items.STONE_PRESSURE_PLATE, Items.OAK_PRESSURE_PLATE,
                            Items.LIGHT_WEIGHTED_PRESSURE_PLATE, Items.HEAVY_WEIGHTED_PRESSURE_PLATE,
                            Items.POLISHED_BLACKSTONE_PRESSURE_PLATE)) {
                        if (wrong != supplied(row.center()).getItem()) assertFalse(plate.test(new ItemStack(wrong)), row.name() + ": " + wrong);
                    }
                }
            }
            assertEquals("minecraft:wooden_pressure_plates", ingredientJson("lightweightometer", "X")
                .getAsJsonObject().get("tag").getAsString());
            for (Item wooden : woodenPlates()) assertTrue(ingredient("lightweightometer", "X").test(new ItemStack(wooden)));
            for (String name : List.of("itemometer", "stackometer")) {
                var chest = ingredient(name, "Y");
                assertEquals(Set.of("minecraft:chest", "minecraft:trapped_chest"), ingredientJson(name, "Y").getAsJsonArray()
                    .asList().stream().map(atom -> atom.getAsJsonObject().get("item").getAsString()).collect(Collectors.toSet()));
                assertTrue(chest.test(new ItemStack(Items.CHEST)));
                assertTrue(chest.test(new ItemStack(Items.TRAPPED_CHEST)));
                for (Item wrong : List.of(Items.BARREL, Items.ENDER_CHEST, Items.HOPPER, Items.SHULKER_BOX))
                    assertFalse(chest.test(new ItemStack(wrong)), name + ": " + wrong);
            }
            for (String name : List.of("fluidometer", "bucketometer", "kilobucketometer")) {
                assertTrue(ingredient(name, "Y").test(new ItemStack(Items.BUCKET)));
                assertFalse(ingredient(name, "Y").test(new ItemStack(Items.WATER_BUCKET)));
            }
        });
    }

    @Test void allNineteenDecodedAssembliesRequireEveryCellAndConsumeHandheldComponents() {
        withSourceTags(() -> {
            for (Row row : ROWS) {
                var recipe = new SourceCraftingRecipe.Serializer().codec().codec().parse(
                    REGISTRIES.createSerializationContext(JsonOps.INSTANCE), SensorCraftingRecipeProvider.recipes().get(row.name())).getOrThrow();
                List<ItemStack> grid = grid(row);
                var input = CraftingInput.of(3, 3, grid);
                assertTrue(recipe.matches(input, null), row.name());
                assertTrue(ItemStack.matches(supplied(row.sensor()), recipe.assemble(input, REGISTRIES)), row.name());
                assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty),
                    "all nine inputs are consumed, including handhelds: " + row.name());
                for (int slot = 0; slot < 9; slot++) {
                    var changed = new ArrayList<>(grid);
                    changed.set(slot, ItemStack.EMPTY);
                    assertFalse(recipe.matches(CraftingInput.of(3, 3, changed), null), row.name() + " missing " + slot);
                    changed.set(slot, new ItemStack(Items.DIRT));
                    var wrong = CraftingInput.of(3, 3, changed);
                    assertFalse(recipe.matches(wrong, null), row.name() + " wrong " + slot);
                    assertTrue(recipe.assemble(wrong, REGISTRIES).isEmpty());
                }
            }
        });
    }

    @Test void allNineteenResetsReturnFreshCanonicalIdentityWithoutCopiedNameOrState() {
        for (Row row : ROWS) {
            var reset = new SourceShapelessRecipe.Serializer().codec().codec().parse(
                REGISTRIES.createSerializationContext(JsonOps.INSTANCE), SensorCraftingRecipeProvider.recipes().get(row.name() + "_reset")).getOrThrow();
            ItemStack canonical = supplied(row.sensor());
            ItemStack configured = canonical.copy();
            configured.set(DataComponents.CUSTOM_NAME, Component.literal("Configured " + row.name()));
            var state = new CompoundTag();
            state.putString("panel", "custom"); state.putLongArray("history", new long[] {123, 456}); state.putInt("mode", 3);
            configured.set(DataComponents.CUSTOM_DATA, CustomData.of(state));
            ItemStack before = configured.copy();
            var input = CraftingInput.of(1, 1, List.of(configured));
            assertTrue(reset.matches(input, null), row.name());
            ItemStack result = reset.assemble(input, REGISTRIES);
            assertTrue(ItemStack.matches(canonical, result), "compare defaults, not absence of default components: " + row.name());
            assertTrue(ItemStack.matches(before, configured), "preview/assemble must not mutate the input");
            assertTrue(reset.getRemainingItems(input).getFirst().isEmpty());
            result.set(DataComponents.CUSTOM_NAME, Component.literal("changed output"));
            assertTrue(ItemStack.matches(canonical, reset.assemble(input, REGISTRIES)), "fresh result per call");
            assertFalse(reset.matches(CraftingInput.of(2, 1, List.of(configured, new ItemStack(Items.STICK))), null));
            for (Row other : ROWS) if (other.id() != row.id())
                assertFalse(reset.matches(CraftingInput.of(1, 1, List.of(supplied(other.sensor()))), null), row.name() + " accepts " + other.name());
        }
    }

    @Test void actualExpandedFormingRecipesSupplySelectedPartsWithoutFreeOrGenericSubstitutes() {
        // These are actual production expansions, not registry-exists evidence or a claim
        // that the three supplied handheld/compact components have manufacturers.
        List<UniversalProcessingRecipe> recipes = FormingRuleCatalog.all();
        for (String material : List.of("red_alloy", "copper", "annealed_copper")) {
            var fine = requireRecipe(recipes, "forming/handlers_292/" + material);
            assertProcess(fine, "wiremill", material, "stick", 1, "wire_fine", 4, 16);
            assertEquals(8, fine.durationTicks());
            assertTrue(fine.fluidInputs().isEmpty());
        }
        var doublePlate = requireRecipe(recipes, "forming/handlers_277/tin_alloy");
        assertProcess(doublePlate, "rolling_mill", "tin_alloy", "ingot_double", 1, "plate_double", 1, 16);
        assertEquals(32, doublePlate.durationTicks());
        var bolt = requireRecipe(recipes, "forming/handlers_635/water/tin_alloy");
        assertProcess(bolt, "cutter", "tin_alloy", "stick", 1, "bolt", 4, 32);
        assertEquals(1, bolt.fluidInputs().size());
        assertEquals("minecraft:water", bolt.fluidInputs().getFirst().fluidId().toString());
        assertEquals(192L * (1 + RuleMaterialProfiles.require(MaterialId.gt6Modern("tin_alloy")).toolQuality()),
            bolt.fluidInputs().getFirst().amountMb());
        var silicon = requireRecipe(recipes, "forming/handlers_264/silicon");
        assertProcess(silicon, "rolling_mill", "silicon", "ingot", 1, "plate", 1, 16);
        for (String material : List.of("copper", "annealed_copper")) {
            var wire = requireRecipe(recipes, "forming/handlers_294/" + material);
            assertProcess(wire, "wiremill", material, "ingot", 1, "wire_gt01", 2, 16);
            assertTrue(wire.itemOutputs().getFirst().itemId().toString().startsWith("gt6modern:transport/electric_wire/"));
        }
        var smallGear = requireRecipe(recipes, "forming/extrusion_handlers_764/ingot/simple/brass");
        assertEquals("gt6modern:extruder", smallGear.recipeMapId().toString());
        assertEquals(2, smallGear.itemInputs().size());
        assertEquals(1, smallGear.itemInputs().getFirst().itemCount());
        assertTrue(smallGear.itemInputs().getFirst().selector().matches(resolve("brass", "ingot", 1)));
        assertEquals(resolve("brass", "gear_gt_small", 1), smallGear.itemOutputs().getFirst());
        assertEquals(StarterEnergyTypes.HEAT, smallGear.energy().energyType());
        assertEquals(16, smallGear.energy().unitsPerTick());
        assertEquals(0, smallGear.itemInputs().get(1).itemCount(), "source mould is retained, not a cheap consumed substitute");
        assertEquals("gt6modern:standalone_multi_item_technological_10026",
            ((RecipeItemSelector.Item) smallGear.itemInputs().get(1).selector()).itemId().toString());
    }

    @Test void writesExactlyThirtyEightGeneratedRecipesAndStableSecondRun(@TempDir Path root) throws Exception {
        var provider = new SensorCraftingRecipeProvider(new PackOutput(root));
        assertFalse(provider.getName().isBlank());
        provider.run(CachedOutput.NO_CACHE).join();
        List<Path> paths;
        try (var files = Files.walk(root)) { paths = files.filter(Files::isRegularFile).sorted().toList(); }
        assertEquals(38, paths.size());
        var bytes = new LinkedHashMap<Path, byte[]>();
        for (Path path : paths) bytes.put(path, Files.readAllBytes(path));
        for (var entry : SensorCraftingRecipeProvider.recipes().entrySet()) {
            Path relative = Path.of("data/gt6modern/recipe/b04/sensor/" + entry.getKey() + ".json");
            assertEquals(entry.getValue(), JsonParser.parseString(Files.readString(root.resolve(relative))));
            assertEquals(entry.getValue(), JsonParser.parseString(Files.readString(
                repoRoot().resolve("neoforge/src/generated/resources").resolve(relative))), "checked-in output: " + entry.getKey());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        try (var files = Files.walk(root)) { assertEquals(paths, files.filter(Files::isRegularFile).sorted().toList()); }
        for (var entry : bytes.entrySet()) assertArrayEquals(entry.getValue(), Files.readAllBytes(entry.getKey()));
    }

    private static void assertProcess(UniversalProcessingRecipe recipe, String map, String material,
            String input, long inputCount, String output, long outputCount, long ru) {
        assertEquals("gt6modern:" + map, recipe.recipeMapId().toString());
        assertEquals(1, recipe.itemInputs().size());
        assertEquals(inputCount, recipe.itemInputs().getFirst().itemCount());
        assertTrue(recipe.itemInputs().getFirst().selector().matches(resolve(material, input, inputCount)), recipe.id().toString());
        var actual = recipe.itemOutputs().getFirst();
        var expected = resolve(material, output, outputCount);
        assertEquals(expected.itemId(), actual.itemId());
        assertEquals(expected.itemCount(), actual.itemCount());
        assertEquals(expected.components(), actual.components());
        assertEquals(StarterEnergyTypes.KINETIC_ROTATION, recipe.energy().energyType());
        assertEquals(ru, recipe.energy().unitsPerTick());
        assertTrue(recipe.durationTicks() > 0);
    }

    private static UniversalProcessingRecipe requireRecipe(List<UniversalProcessingRecipe> recipes, String path) {
        return recipes.stream().filter(recipe -> recipe.id().toString().equals("gt6modern:" + path)).findFirst()
            .orElseThrow(() -> new AssertionError("Unavailable upstream manufacturing path: gt6modern:" + path));
    }

    private static boolean atomMatchesDescriptor(JsonObject atom, RecipeItemStack expected) {
        if (expected.components().isEmpty()) return atom.keySet().equals(Set.of("item"))
            && atom.get("item").getAsString().equals(expected.itemId().toString());
        if (!atom.keySet().equals(Set.of("type", "items", "components"))) return false;
        if (!atom.get("type").getAsString().equals("neoforge:components")
                || !atom.get("items").getAsString().equals(expected.itemId().toString())) return false;
        var components = new JsonObject();
        expected.components().forEach((key, value) -> components.add(key.toString(), JsonParser.parseString(value)));
        return components.equals(atom.getAsJsonObject("components"));
    }

    private static List<ItemStack> grid(Row row) {
        var result = new ArrayList<ItemStack>();
        for (char symbol : row.pattern().replace("/", "").toCharArray()) result.add(supplied(switch (symbol) {
            case 'W' -> "red_alloy/wire_fine";
            case 'P' -> "tin_alloy/plate_double";
            case 'B' -> "tin_alloy/bolt";
            case 'G' -> "minecraft:glass";
            case 'R' -> "minecraft:redstone";
            case 'C' -> "minecraft:comparator";
            case 'X' -> row.center();
            case 'Y' -> row.side();
            default -> throw new AssertionError(symbol);
        }));
        return result;
    }

    private static Ingredient ingredient(String name, String symbol) { return decodeIngredient(ingredientJson(name, symbol)); }
    private static void assertItemBinding(String name, String symbol, String id) {
        var expected = new JsonObject(); expected.addProperty("item", id);
        assertEquals(expected, ingredientJson(name, symbol), name + "/" + symbol);
    }
    private static Ingredient decodeIngredient(JsonElement json) {
        return Ingredient.CODEC.parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
    }
    private static JsonElement ingredientJson(String name, String symbol) {
        return SensorCraftingRecipeProvider.recipes().get(name).getAsJsonObject("key").getAsJsonObject(symbol).get("ingredient");
    }
    private static ItemStack form(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }
    private static RecipeItemStack resolve(String material, String form, long count) {
        return CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }
    private static ItemStack supplied(String descriptor) {
        ItemStack stack;
        if (descriptor.contains(":")) stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(descriptor)));
        else {
            var parts = descriptor.split("/");
            stack = ADAPTER.toMinecraftOutput(resolve(parts[0], parts[1], 1), REGISTRIES);
        }
        assertFalse(stack.isEmpty(), descriptor);
        return stack;
    }
    private static String id(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(); }
    private static Path repoRoot() { return Path.of(System.getProperty("gt6modern.repoRoot")); }

    // Unit tests bind only these declared tag fixtures and restore all prior registry tags.
    // Actual loaded datapack/tag membership is exercised by the native acquisition tests.
    private static void withSourceTags(Runnable test) {
        Map<TagKey<Item>, List<Holder<Item>>> before = new HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair -> before.put(pair.getFirst(), pair.getSecond().stream().toList()));
        var bound = new HashMap<>(before);
        bound.put(TagKey.create(Registries.ITEM, ResourceLocation.parse("c:glass_blocks/colorless")),
            List.of(BuiltInRegistries.ITEM.wrapAsHolder(Items.GLASS)));
        bound.put(TagKey.create(Registries.ITEM, ResourceLocation.parse("minecraft:wooden_pressure_plates")),
            woodenPlates().stream().map(BuiltInRegistries.ITEM::wrapAsHolder).toList());
        try { BuiltInRegistries.ITEM.bindTags(bound); test.run(); }
        finally { BuiltInRegistries.ITEM.bindTags(before); }
    }
    private static List<Item> woodenPlates() {
        return List.of(Items.OAK_PRESSURE_PLATE, Items.SPRUCE_PRESSURE_PLATE, Items.BIRCH_PRESSURE_PLATE,
            Items.JUNGLE_PRESSURE_PLATE, Items.ACACIA_PRESSURE_PLATE, Items.DARK_OAK_PRESSURE_PLATE,
            Items.MANGROVE_PRESSURE_PLATE, Items.CHERRY_PRESSURE_PLATE, Items.BAMBOO_PRESSURE_PLATE,
            Items.CRIMSON_PRESSURE_PLATE, Items.WARPED_PRESSURE_PLATE);
    }
    private record Row(String name, int id, int line, String pattern, String costs,
            String center, String centerSource, String side, String sideSource) {
        String sensor() { return "gt6modern:machine/sensor/" + id; }
    }
}
