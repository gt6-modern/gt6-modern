// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.rule.OtherCokeOvenRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Independent fixed-source oracle for every direct CokeOven call in Other775-815. */
class OtherCokeOvenSourceParityTest {
    private static final String SOURCE = "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    private static final Pattern ITEM = Pattern.compile(
        "([A-Za-z0-9_]+)\\s*\\.mat\\(MT\\.([A-Za-z0-9_]+)\\s*,\\s*([0-9]+)\\s*\\)");
    private static final Pattern FLUID = Pattern.compile(
        "MT\\.([A-Za-z0-9_]+)\\s*\\.liquid\\(\\s*([^,]+),\\s*F\\s*\\)");
    private static final Pattern SOURCE_ID = Pattern.compile("/source_(\\d{4})$");
    private static final Map<String, String> FORMS = Map.ofEntries(
        Map.entry("gem", "gem"), Map.entry("nugget", "nugget"),
        Map.entry("chunkGt", "chunk_gt"), Map.entry("billet", "billet"),
        Map.entry("ingot", "ingot"), Map.entry("oreRaw", "ore_raw"),
        Map.entry("crushed", "crushed"), Map.entry("crushedTiny", "crushed_tiny"),
        Map.entry("crushedPurified", "crushed_purified"),
        Map.entry("crushedPurifiedTiny", "crushed_purified_tiny"),
        Map.entry("crushedCentrifuged", "crushed_centrifuged"),
        Map.entry("crushedCentrifugedTiny", "crushed_centrifuged_tiny"),
        Map.entry("blockRaw", "block_raw"), Map.entry("blockIngot", "block_ingot"),
        Map.entry("blockGem", "block_gem"), Map.entry("dust", "dust"),
        Map.entry("dustTiny", "dust_tiny"), Map.entry("blockDust", "block_dust")
    );
    private static final List<Call> EXPECTED = List.of(
        call(775, "Coal", "gem", 1, "Creosote", 500, 3600, item("CoalCoke", "gem", 1)),
        call(776, "Coal", "nugget", 9, "Creosote", 500, 3600, item("CoalCoke", "ingot", 1)),
        call(777, "Coal", "chunkGt", 4, "Creosote", 500, 3600, item("CoalCoke", "ingot", 1)),
        call(778, "Coal", "billet", 3, "Creosote", 1000, 7200, item("CoalCoke", "ingot", 2)),
        call(779, "Coal", "ingot", 1, "Creosote", 500, 3600, item("CoalCoke", "ingot", 1)),
        call(780, "Coal", "oreRaw", 1, "Creosote", 1000, 7200, item("CoalCoke", "ingot", 2)),
        call(781, "Coal", "crushed", 1, "Creosote", 500, 3600, item("CoalCoke", "ingot", 1)),
        call(782, "Coal", "crushedTiny", 9, "Creosote", 500, 3600, item("CoalCoke", "ingot", 1)),
        call(783, "Coal", "crushedPurified", 1, "Creosote", 500, 3600, repeated("CoalCoke", "chunkGt", 5)),
        call(784, "Coal", "crushedPurifiedTiny", 9, "Creosote", 500, 3600, repeated("CoalCoke", "chunkGt", 5)),
        call(785, "Coal", "crushedCentrifuged", 1, "Creosote", 500, 3600, repeated("CoalCoke", "chunkGt", 6)),
        call(786, "Coal", "crushedCentrifugedTiny", 9, "Creosote", 500, 3600, repeated("CoalCoke", "chunkGt", 6)),
        call(787, "Coal", "blockRaw", 1, "Creosote", 9000, 32400, item("CoalCoke", "blockIngot", 2)),
        call(788, "Coal", "blockIngot", 1, "Creosote", 4500, 32400, item("CoalCoke", "blockIngot", 1)),
        call(789, "Coal", "blockGem", 1, "Creosote", 4500, 32400, item("CoalCoke", "blockGem", 1)),
        call(791, "Lignite", "gem", 1, "Creosote", 750, 3600, item("LigniteCoke", "gem", 1)),
        call(792, "Lignite", "nugget", 9, "Creosote", 750, 3600, item("LigniteCoke", "ingot", 1)),
        call(793, "Lignite", "chunkGt", 4, "Creosote", 750, 3600, item("LigniteCoke", "ingot", 1)),
        call(794, "Lignite", "billet", 3, "Creosote", 1500, 7200, item("LigniteCoke", "ingot", 2)),
        call(795, "Lignite", "ingot", 1, "Creosote", 750, 3600, item("LigniteCoke", "ingot", 1)),
        call(796, "Lignite", "oreRaw", 1, "Creosote", 1500, 7200, item("LigniteCoke", "ingot", 2)),
        call(797, "Lignite", "crushed", 1, "Creosote", 750, 3600, item("LigniteCoke", "ingot", 1)),
        call(798, "Lignite", "crushedTiny", 9, "Creosote", 750, 3600, item("LigniteCoke", "ingot", 1)),
        call(799, "Lignite", "crushedPurified", 1, "Creosote", 750, 3600, repeated("LigniteCoke", "chunkGt", 5)),
        call(800, "Lignite", "crushedPurifiedTiny", 9, "Creosote", 750, 3600, repeated("LigniteCoke", "chunkGt", 5)),
        call(801, "Lignite", "crushedCentrifuged", 1, "Creosote", 750, 3600, repeated("LigniteCoke", "chunkGt", 6)),
        call(802, "Lignite", "crushedCentrifugedTiny", 9, "Creosote", 750, 3600, repeated("LigniteCoke", "chunkGt", 6)),
        call(803, "Lignite", "blockRaw", 1, "Creosote", 13500, 32400, item("LigniteCoke", "blockIngot", 2)),
        call(804, "Lignite", "blockIngot", 1, "Creosote", 6750, 32400, item("LigniteCoke", "blockIngot", 1)),
        call(805, "Lignite", "blockGem", 1, "Creosote", 6750, 32400, item("LigniteCoke", "blockGem", 1)),
        call(807, "Oilshale", "dust", 1, "Oil", 250, 3600, item("Asphalt", "dustTiny", 1)),
        call(808, "Oilshale", "oreRaw", 1, "Oil", 500, 7200, item("Asphalt", "dustTiny", 2)),
        call(809, "Oilshale", "crushed", 1, "Oil", 250, 3600, item("Asphalt", "dustTiny", 1)),
        call(810, "Oilshale", "crushedTiny", 9, "Oil", 250, 3600, item("Asphalt", "dustTiny", 1)),
        call(811, "Oilshale", "crushedPurified", 1, "Oil", 250, 3600, item("Asphalt", "dustTiny", 1)),
        call(812, "Oilshale", "crushedPurifiedTiny", 9, "Oil", 250, 3600, item("Asphalt", "dustTiny", 1)),
        call(813, "Oilshale", "crushedCentrifuged", 1, "Oil", 250, 3600, item("Asphalt", "dustTiny", 1)),
        call(814, "Oilshale", "crushedCentrifugedTiny", 9, "Oil", 250, 3600, item("Asphalt", "dustTiny", 1)),
        call(815, "Oilshale", "blockDust", 1, "Oil", 2250, 32400, item("Asphalt", "dust", 1))
    );

    @BeforeAll
    static void requireSource() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void sourceContainsExactlyTheThirtyNineEnumeratedCalls() throws Exception {
        assertEquals(EXPECTED, sourceCalls());
    }

    @Test
    void allDefinitionsMatchTheIndependentSourceOracleSlotForSlot() {
        assertEquals(EXPECTED.stream().map(OtherCokeOvenSourceParityTest::modernize).toList(),
            OtherCokeOvenRuleDefinitions.all39().stream()
                .map(OtherCokeOvenSourceParityTest::actual).toList());
    }

    @Test
    void additionalSetExcludesPreciselyTheReviewedCoal4Lignite4Oilshale7Calls() {
        var existingLines = Set.of(776, 779, 781, 782, 792, 795, 797, 798,
            807, 809, 810, 811, 812, 813, 814);
        assertEquals(EXPECTED.stream().map(Call::line).filter(line -> !existingLines.contains(line)).toList(),
            OtherCokeOvenRuleDefinitions.additional24().stream()
                .map(OtherCokeOvenSourceParityTest::sourceLine).toList());
    }

    private static List<Call> sourceCalls() throws Exception {
        var path = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference").resolve(SOURCE);
        var lines = JavaSourceSanitizer.stripComments(Files.readString(path)).split("\\R");
        var result = new ArrayList<Call>();
        var fluids = CompleteFluidCatalog.loadDefault();
        for (int line = 775; line <= 815; line++) {
            String text = lines[line - 1];
            int marker = text.indexOf("RM.CokeOven.addRecipe1(");
            if (marker < 0) continue;
            int open = text.indexOf('(', marker);
            var args = LegacyRecipeCatalogGenerator.splitArguments(text.substring(open + 1,
                LegacyRecipeCatalogGenerator.closeParen(text, open))).stream().map(String::trim).toList();
            assertTrue(args.size() >= 7, "source call " + line);
            assertEquals("T", args.get(0), "enabled flag " + line);
            assertEquals("0", args.get(1), "zero electricity " + line);
            assertEquals("NF", args.get(4), "no fluid input " + line);
            var input = parseItem(args.get(3));
            var fluid = FLUID.matcher(args.get(5));
            assertTrue(fluid.matches(), "fluid output " + line);
            long unit = fluids.resolveLegacyName(fluid.group(1)).orElseThrow().amountPerMaterialUnitMb();
            var outputs = args.subList(6, args.size()).stream().map(OtherCokeOvenSourceParityTest::parseItem).toList();
            result.add(new Call(line, input, fluid.group(1), number(fluid.group(2), unit),
                Long.parseLong(args.get(2).replaceAll("\\s+", "")), outputs));
        }
        return List.copyOf(result);
    }

    private static Item parseItem(String expression) {
        var matcher = ITEM.matcher(expression);
        assertTrue(matcher.matches(), expression);
        return new Item(matcher.group(2), matcher.group(1), Long.parseLong(matcher.group(3)));
    }

    private static Call modernize(Call call) {
        return new Call(call.line(), modern(call.input()), "gt6modern:" + snake(call.fluid()),
            call.fluidMb(), call.duration(), call.outputs().stream()
                .map(OtherCokeOvenSourceParityTest::modern).toList());
    }

    private static Item modern(Item item) {
        return new Item(snake(item.material()), FORMS.get(item.form()), item.count());
    }

    private static Call actual(UniversalProcessingRecipe recipe) {
        assertEquals(StarterRecipeMaps.COKE_OVEN, recipe.recipeMapId(), recipe.id().toString());
        assertEquals(1, recipe.itemInputs().size(), recipe.id().toString());
        var input = recipe.itemInputs().getFirst();
        assertEquals(1, recipe.fluidOutputs().size(), recipe.id().toString());
        assertTrue(recipe.fluidInputs().isEmpty(), recipe.id().toString());
        assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType(), recipe.id().toString());
        assertEquals(0, recipe.energy().unitsPerTick(), recipe.id().toString());
        assertEquals(0, recipe.specialValue(), recipe.id().toString());
        assertEquals(RecipeFlags.LEGACY_DEFAULTS, recipe.flags(), recipe.id().toString());
        assertEquals(java.util.Collections.nCopies(recipe.itemOutputs().size(), 10000), recipe.outputChances(),
            recipe.id().toString());
        var output = recipe.fluidOutputs().getFirst();
        return new Call(sourceLine(recipe), actualInput(recipe, input), output.fluidId().toString(),
            output.amountMb(), recipe.durationTicks(), recipe.itemOutputs().stream().map(stack -> {
                String material = stack.components().get(
                    org.gt6modern.core.registry.NamespacedId.parse("gt6modern:material_id"));
                assertTrue(material != null && material.startsWith("\"gt6modern:") && material.endsWith("\""),
                    recipe.id().toString());
                return new Item(material.substring("\"gt6modern:".length(), material.length() - 1),
                    MaterialFormKeys.formPathOf(stack.itemId().path()), stack.itemCount());
            }).toList());
    }

    private static Item actualInput(UniversalProcessingRecipe recipe, org.gt6modern.core.recipe.RecipeIngredient input) {
        return switch (input.selector()) {
            case RecipeItemSelector.CatalogMaterial selector -> new Item(
                selector.materialId().value().path(), selector.formPath(), input.itemCount());
            case RecipeItemSelector.Item selector -> {
                assertEquals(775, sourceLine(recipe), "only source Coal gem has a native item override");
                assertEquals("minecraft:coal", selector.itemId().toString());
                assertTrue(selector.components().isEmpty());
                yield new Item("coal", "gem", input.itemCount());
            }
            default -> throw new AssertionError("Non-canonical CokeOven selector " + input.selector());
        };
    }

    private static int sourceLine(UniversalProcessingRecipe recipe) {
        var matcher = SOURCE_ID.matcher(recipe.id().toString());
        assertTrue(matcher.find(), "reversible source ID " + recipe.id());
        return Integer.parseInt(matcher.group(1));
    }

    private static long number(String expression, long unit) {
        String[] values = expression.replaceAll("\\s+", "").split("(?=[*/])|(?<=[*/])");
        long result = literal(values[0], unit);
        for (int index = 1; index < values.length; index += 2) {
            result = values[index].equals("*")
                ? Math.multiplyExact(result, literal(values[index + 1], unit))
                : result / literal(values[index + 1], unit);
        }
        return result;
    }

    private static long literal(String token, long unit) {
        if (token.equals("U")) return unit;
        if (token.startsWith("U")) return unit / Long.parseLong(token.substring(1));
        return Long.parseLong(token);
    }

    private static String snake(String legacy) {
        return switch (legacy) {
            case "Coal" -> "coal";
            case "CoalCoke" -> "coal_coke";
            case "Lignite" -> "lignite";
            case "LigniteCoke" -> "lignite_coke";
            case "Oilshale" -> "oil_shale";
            case "Asphalt" -> "asphalt";
            case "Creosote" -> "creosote";
            case "Oil" -> "oil";
            default -> throw new IllegalArgumentException("Unexpected legacy identity " + legacy);
        };
    }

    private static Call call(int line, String material, String form, long count,
            String fluid, long fluidMb, long duration, Item... outputs) {
        return new Call(line, item(material, form, count), fluid, fluidMb, duration, List.of(outputs));
    }

    private static Call call(int line, String material, String form, long count,
            String fluid, long fluidMb, long duration, List<Item> outputs) {
        return new Call(line, item(material, form, count), fluid, fluidMb, duration, outputs);
    }

    private static Item item(String material, String form, long count) {
        return new Item(material, form, count);
    }

    private static Item[] repeated(String material, String form, int count) {
        var items = new Item[count];
        java.util.Arrays.fill(items, item(material, form, 1));
        return items;
    }

    private record Item(String material, String form, long count) {}
    private record Call(int line, Item input, String fluid, long fluidMb, long duration, List<Item> outputs) {}
}
