// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.recipe.rule.ExtruderRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Independent source oracle: expected records come from pinned calls, never the runtime table. */
class ExtruderSourceParityTest {
    private static final String SOURCE = "src/main/java/gregtech/loaders/c/Loader_Recipes_Extruder.java";
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("extruder");
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final CompleteTransportCatalog TRANSPORT = CompleteTransportCatalog.loadDefault();
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();

    @BeforeAll static void requireLegacy() { LegacyReferenceAvailability.assumePresent(); }

    // Catches omissions and parameter drift anywhere in the fixed material/native-vanilla domain.
    @Test void everyFixedSourceCallHasItsExactExecutableResult() throws Exception {
        var recipes = ExtruderRuleDefinitions.all();
        var shapes = shapeIdentities();
        int checked = 0;
        for (var call : calls()) {
            if (call.line() >= 200) continue;
            var a = call.args();
            var first = fixedInput(a.get(7));
            var second = shape(a.get(8), shapes);
            var matches = recipes.stream().filter(recipe -> sourceLine(recipe) == call.line()).toList();
            assertEquals(1, matches.size(), "source " + call.line());
            var recipe = matches.getFirst();
            assertEquals(MAP, recipe.recipeMapId());
            assertEquals(Long.parseLong(a.get(5).trim()), recipe.energy().unitsPerTick());
            assertEquals(Long.parseLong(a.get(6).trim()), recipe.durationTicks());
            assertEquals(new RecipeFlags(false, true, true), recipe.flags());
            assertEquals(0, recipe.specialValue());
            assertEquals(0, recipe.selector());
            assertEquals(List.of(), recipe.fluidInputs());
            assertEquals(List.of(), recipe.fluidOutputs());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(2, recipe.itemInputs().size());
            var allocation = UniversalRecipeMatcher.match(recipe,
                List.of(first.stack(), second), List.of()).orElseThrow();
            assertEquals(List.of(new RecipeItemAllocation(0, 0, first.consumed()),
                new RecipeItemAllocation(1, 1, 0)), allocation.itemAllocations(), "source " + call.line());
            assertEquals(List.of(output(a.get(9))), recipe.itemOutputs(), "source " + call.line());
            checked++;
        }
        assertEquals(150, checked, "Every fixed call, including the eight source Basalt fallbacks");
    }

    // Catches wrong material-set expansion, native override loss, incorrect unit scaling and optional substitutes.
    @Test void allTwentyFiveLoopBodiesMatchTheirSourceConditionsAndCompleteRecipeValues() throws Exception {
        var recipes = ExtruderRuleDefinitions.all();
        var shapes = shapeIdentities();
        int checked = 0, optional = 0;
        for (var call : calls()) {
            if (call.line() < 200) continue;
            List<Expected> expected = new ArrayList<>();
            var a = call.args();
            var target = loopOutput(a.get(9));
            if (target.isEmpty()) optional++;
            else for (String symbol : call.materials()) {
                var material = MATERIALS.resolveLegacySymbol(symbol).orElseThrow().id();
                for (var prefix : CONTENT.activeForms()) {
                    if (prefix.legacyTags().stream().noneMatch(Set.of("EXTRUDER_FODDER", "INGOT_BASED", "GEM_BASED", "DUST_BASED")::contains)) continue;
                    long amount = sourceUnits(prefix.materialAmountExpression());
                    if (amount < 648648000L / 64 || amount > 648648000L || 648648000L % amount != 0) continue;
                    long count = 648648000L / amount;
                    boolean triple = a.get(7).trim().startsWith("ST.mul_");
                    if (triple && count * 3 > prefix.stackSize()) continue;
                    if (triple) count *= 3;
                    Optional<RecipeItemStack> input = form(material, prefix.path(), count);
                    if (input.isEmpty()) continue;
                    if (a.get(9).trim().equals("tPlate") && input.orElseThrow().itemId().toString().equals("minecraft:glass_pane")) continue;
                    long duration = symbol.equals("MT.Zr") ? 216 : triple ? 192 : 64;
                    long rate = symbol.equals("MT.Zr") ? 96 : 16;
                    var stack = input.orElseThrow();
                    expected.add(new Expected(List.of(new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), count),
                        new RecipeIngredient(new RecipeItemSelector.Item(shape(a.get(8), shapes).itemId(), Map.of()), 0)),
                        List.of(target.orElseThrow()), duration, rate));
                }
            }
            var actual = new ArrayList<>(recipes.stream().filter(recipe -> sourceLine(recipe) == call.line()).toList());
            assertEquals(expected.size(), actual.size(), "expanded source " + call.line());
            for (var want : expected) {
                int found = -1;
                for (int index = 0; index < actual.size(); index++) {
                    var recipe = actual.get(index);
                    if (recipe.itemInputs().equals(want.inputs()) && recipe.itemOutputs().equals(want.outputs())
                            && recipe.durationTicks() == want.duration() && recipe.energy().unitsPerTick() == want.rate()) {
                        found = index;
                        break;
                    }
                }
                assertTrue(found >= 0, "source " + call.line() + " missing exact executable row " + want);
                var recipe = actual.remove(found);
                assertEquals(MAP, recipe.recipeMapId());
                assertEquals(new RecipeFlags(false, true, true), recipe.flags());
                assertEquals(0, recipe.selector());
                assertEquals(0, recipe.specialValue());
                assertEquals(List.of(10000), recipe.outputChances());
                assertTrue(recipe.fluidInputs().isEmpty());
                assertTrue(recipe.fluidOutputs().isEmpty());
                var inputs = want.inputs().stream().map(ingredient -> {
                    var selector = (RecipeItemSelector.Item) ingredient.selector();
                    return new RecipeItemStack(selector.itemId(), Math.max(1, ingredient.itemCount()), Set.of(), selector.components(),
                        new RecipeComponentPatch(selector.components(), Set.of()), Optional.empty());
                }).toList();
                var matched = UniversalRecipeMatcher.match(recipe, inputs, List.of()).orElseThrow();
                assertEquals(List.of(new RecipeItemAllocation(0, 0, want.inputs().getFirst().itemCount()),
                    new RecipeItemAllocation(1, 1, 0)), matched.itemAllocations());
            }
            checked++;
        }
        assertEquals(25, checked);
        assertEquals(10, optional, "FR/FRMB capsules and IC2 cell/tin can are unavailable without those mods");
    }

    private record Expected(List<RecipeIngredient> inputs, List<RecipeItemStack> outputs, long duration, long rate) {}

    private static Optional<RecipeItemStack> form(MaterialId material, String path, long count) {
        if (material.equals(MaterialId.gt6Modern("glass")) && Set.of("plate", "plate_gem").contains(path))
            return Optional.of(item("minecraft:glass_pane", count));
        var wire = TRANSPORT.find(TransportKind.ELECTRIC_WIRE, material, path);
        if (wire.isPresent()) return Optional.of(item(wire.orElseThrow().id().toString(), count));
        String pipeVariant = switch (path) {
            case "pipe_tiny" -> "tiny";
            case "pipe_small" -> "small";
            case "pipe_medium" -> "medium";
            case "pipe_large" -> "large";
            case "pipe_huge" -> "huge";
            case "pipe_quadruple" -> "quadruple";
            case "pipe_nonuple" -> "nonuple";
            default -> null;
        };
        if (pipeVariant != null) {
            var pipe = TRANSPORT.find(TransportKind.FLUID_PIPE, material, pipeVariant);
            if (pipe.isPresent()) return Optional.of(item(pipe.orElseThrow().id().toString(), count));
        }
        if (!CONTENT.supports(material, path)) return Optional.empty();
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\"");
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + path), count,
            Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty()));
    }

    private static long sourceUnits(String expression) {
        var match = Pattern.compile("U(\\d+)?(?:\\*(\\d+))?").matcher(expression.replace(" ", ""));
        assertTrue(match.matches(), "Unsupported source amount " + expression);
        long divider = match.group(1) == null ? 1 : Long.parseLong(match.group(1));
        long multiplier = match.group(2) == null ? 1 : Long.parseLong(match.group(2));
        return 648648000L / divider * multiplier;
    }

    private static Optional<RecipeItemStack> loopOutput(String expression) {
        String source = expression.trim();
        if (source.equals("tPlate")) return Optional.of(item("minecraft:glass_pane", 1));
        if (source.startsWith("OP.")) return Optional.of(output(source));
        var call = Pattern.compile("IL\\.(\\w+)\\.get\\((\\d+)\\)").matcher(source);
        assertTrue(call.matches(), source);
        String id = switch (call.group(1)) {
            case "FR_WaxCapsule", "FR_RefractoryCapsule", "FR_MagicCapsule", "Cell_Empty", "IC2_Food_Can_Empty" -> null;
            case "Pill_Empty" -> "gt6modern:standalone_multi_item_food_31000";
            case "Bottle_Empty" -> "minecraft:glass_bottle";
            case "PlasticCan" -> "gt6modern:machine/fluid_tank/32715";
            case "Food_Can_Empty" -> "gt6modern:standalone_multi_item_random_tools_998";
            case "Reactor_Rod_Empty" -> "gt6modern:machine/nuclear_reactor/9201";
            default -> throw new AssertionError("Unclassified source output " + source);
        };
        return id == null ? Optional.empty() : Optional.of(item(id, Long.parseLong(call.group(2))));
    }

    private record Call(int line, List<String> args, List<String> materials) {}
    private record Input(RecipeItemStack stack, long consumed) {}

    private static List<Call> calls() throws Exception {
        var lines = JavaSourceSanitizer.stripComments(Files.readString(legacy().resolve(SOURCE))).split("\\R");
        var result = new ArrayList<Call>();
        List<String> materials = List.of();
        for (int index = 0; index < lines.length; index++) {
            var loop = Pattern.compile("new OreDictMaterial\\[\\]\\s*\\{([^}]+)}").matcher(lines[index]);
            if (loop.find()) materials = java.util.Arrays.stream(loop.group(1).split(",")).map(String::trim).toList();
            int call = lines[index].indexOf("RM.Extruder.addRecipe2(");
            if (call < 0) continue;
            int open = lines[index].indexOf('(', call);
            var args = LegacyRecipeCatalogGenerator.splitArguments(lines[index].substring(open + 1,
                LegacyRecipeCatalogGenerator.closeParen(lines[index], open)));
            assertEquals(10, args.size(), "source " + (index + 1));
            assertEquals(List.of("T", "F", "F", "F"), args.subList(0, 4).stream().map(String::trim).toList());
            result.add(new Call(index + 1, args, materials));
        }
        assertEquals(175, result.size());
        return result;
    }

    private static int sourceLine(UniversalProcessingRecipe recipe) {
        var match = Pattern.compile("/source_(\\d{4})(?:/|$)").matcher(recipe.id().toString());
        assertTrue(match.find(), "Every extruder instance retains its exact source line: " + recipe.id());
        return Integer.parseInt(match.group(1));
    }

    private static Map<String, String> shapeIdentities() throws Exception {
        String source = Files.readString(legacy().resolve("src/main/java/gregtech/items/MultiItemTechnological.java"));
        var pattern = Pattern.compile("IL\\.(Shape_(?:Extruder|SimpleEx)_\\w+)\\s*\\.set\\(addItem\\((\\d+),");
        var matcher = pattern.matcher(source);
        var ids = new java.util.HashMap<String, String>();
        while (matcher.find()) ids.put(matcher.group(1), "gt6modern:standalone_multi_item_technological_" + matcher.group(2));
        return Map.copyOf(ids);
    }

    private static RecipeItemStack shape(String expression, Map<String, String> ids) {
        var match = Pattern.compile("IL\\.(Shape_\\w+)\\s*\\.get\\(0\\)").matcher(expression.trim());
        assertTrue(match.matches(), expression);
        return item(ids.get(match.group(1)), 1);
    }

    private static Input fixedInput(String expression) {
        var module = Pattern.compile("IL\\.Module_(Stone|Basalt|Blackstone)_Generator\\.get\\(0\\)").matcher(expression.trim());
        if (module.matches()) {
            int id = switch (module.group(1)) { case "Stone" -> 6000; case "Basalt" -> 6001; default -> 6002; };
            return new Input(item("gt6modern:standalone_multi_item_random_tools_" + id, 1), 0);
        }
        var nativeInput = Pattern.compile("ST.make\\(Blocks\\.(stone|cobblestone),\\s*(\\d+),\\s*W\\)").matcher(expression.trim());
        assertTrue(nativeInput.matches(), expression);
        long count = Long.parseLong(nativeInput.group(2));
        return new Input(item("minecraft:" + nativeInput.group(1), count), count);
    }

    private static RecipeItemStack output(String expression) {
        if (expression.contains("BlocksGT.Basalt")) {
            // The owner-approved source fallback preserves STONE0 versus BRICK3, never modern blackstone.
            assertTrue(expression.contains("BlockStones.BRICK") || expression.contains("BlockStones.STONE"));
            return item(expression.contains("BlockStones.BRICK") ? "gt6modern:basalt_bricks" : "gt6modern:basalt", 1);
        }
        var form = Pattern.compile("OP\\.(\\w+)\\.mat\\((MT\\.[\\w.]+),\\s*(\\d+)\\)").matcher(expression.trim());
        if (form.matches()) {
            var material = MATERIALS.resolveLegacySymbol(form.group(2)).orElseThrow().id();
            var path = CONTENT.forms().stream().filter(value -> value.legacyId().equals(form.group(1)))
                .findFirst().orElseThrow().path();
            assertTrue(CONTENT.supports(material, path));
            var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\"");
            return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + path), Long.parseLong(form.group(3)),
                Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty());
        }
        var block = Pattern.compile("ST.make\\(Blocks\\.(stone|stonebrick),\\s*1,\\s*0\\)").matcher(expression.trim());
        assertTrue(block.matches(), expression);
        return item(block.group(1).equals("stone") ? "minecraft:stone" : "minecraft:stone_bricks", 1);
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Path legacy() {
        return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference");
    }
}
