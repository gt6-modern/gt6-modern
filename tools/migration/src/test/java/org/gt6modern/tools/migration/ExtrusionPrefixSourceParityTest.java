// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.recipe.rule.*;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ExtrusionPrefixSourceParityTest {
    private static final long U = 648648000L;
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final CompleteTransportCatalog TRANSPORT = CompleteTransportCatalog.loadDefault();
    private static final Set<String> NORMAL_TAGS = Set.of("EXTRUDER_FODDER", "INGOT_BASED", "GEM_BASED");
    private static final Set<String> SIMPLE_TAGS = Set.of("EXTRUDER_FODDER", "INGOT_BASED", "GEM_BASED", "DUST_BASED");

    @BeforeAll static void requireLegacy() { LegacyReferenceAvailability.assumePresent(); }

    // A missing shape/prefix, a changed ratio/cap or incorrect heat branch fails this full source oracle.
    @Test void everySourceCallExpandsItsCompletePrefixAndHeatTemplateSet() throws Exception {
        var expected = expected();
        var actual = ExtrusionPrefixRuleDefinitions.all();
        assertEquals(expected.size(), actual.size(), "Complete58 source calls expanded across eligible prefixes and modes");
        var seen = new java.util.HashSet<String>();
        for (var source : actual) {
            var template = source.template();
            String key = key(source.sourceLine(), template.inputs().getFirst().formPath(), template.energy().unitsPerTick());
            assertTrue(seen.add(key), "Duplicate handler " + key);
            var want = expected.get(key);
            assertNotNull(want, "Unexpected handler " + key);
            assertEquals(List.of(new PrefixRecipeRule.FormAmount(want.input(), want.inputUnits(), want.inputCount())), template.inputs());
            assertEquals(want.outputs(), template.outputs());
            assertEquals(List.of(new RecipeIngredient(new RecipeItemSelector.Item(mould(want.mould()).itemId(), Map.of()), 0)), template.additionalInputs());
            assertEquals(List.of(), template.additionalOutputs());
            assertEquals(List.of(), template.fluidInputsPerUnit());
            assertEquals(List.of(), template.fluidOutputsPerUnit());
            assertEquals(java.util.Collections.nCopies(want.outputs().size(), 10000), template.chances());
            assertEquals(RecipeMapId.gt6Modern("extruder"), template.map());
            assertEquals(StarterEnergyTypes.HEAT, template.energy().energyType());
            assertEquals(want.duration(), template.durationTicks());
            assertEquals(0, template.multiplier());
            assertFalse(template.flatFluidCosts());
            assertFalse(template.pulverizedRemains());
            assertEquals(PrefixRecipeRule.Transform.FORGING, template.transform());
        }
        assertEquals(expected.keySet(), seen);
    }

    // Executes every template with real material profiles and independent item descriptors, plus rejection predicates.
    @Test void allTemplatesPreserveSourceMaterialConditionsAndExecutableValues() throws Exception {
        var expected = expected();
        var actual = ExtrusionPrefixRuleDefinitions.all();
        assertFalse(actual.isEmpty(), "Prefix extrusion definitions must exist before consumption can be verified");
        int executed = 0;
        for (var source : actual) {
            var template = source.template();
            var want = expected.get(key(source.sourceLine(), template.inputs().getFirst().formPath(), template.energy().unitsPerTick()));
            assertNotNull(want);
            for (String name : List.of("copper", "tungsten", "plastic", "meat_raw")) {
                var profile = RuleMaterialProfiles.require(MaterialId.gt6Modern(name));
                boolean allowed = allowed(want, profile);
                assertEquals(allowed, template.condition().test(profile));
                var target = RuleMaterialProfiles.require(profile.forging().materialId());
                var input = form(profile.materialId(), want.input(), want.inputCount());
                var outputs = want.outputs().stream().map(output -> form(target.materialId(), output.formPath(), output.count())).toList();
                boolean available = allowed && input.isPresent() && outputs.stream().allMatch(Optional::isPresent);
                var recipe = template.expand(profile, CatalogRecipeFormResolver::resolve, RuleMaterialProfiles::require);
                assertEquals(available, recipe.isPresent(), "availability " + template.idPrefix() + "/" + name);
                if (recipe.isPresent()) {
                    executed++;
                    var value = recipe.orElseThrow();
                    long duration = want.duration() == 0
                        ? Math.max(16, 1 + (long) Math.abs((target.meltingPointKelvin() - 293.0)
                            * (profile.gramsPerCubicCentimeter() * 111.111111 * want.inputUnits() * want.inputCount() / U) / (75 * want.rate())))
                        : want.duration();
                    assertEquals(duration, value.durationTicks());
                    assertEquals(want.rate(), value.energy().unitsPerTick());
                    assertEquals(StarterEnergyTypes.HEAT, value.energy().energyType());
                    assertEquals(outputs.stream().map(Optional::orElseThrow).toList(), value.itemOutputs());
                    assertEquals(java.util.Collections.nCopies(outputs.size(), 10000), value.outputChances());
                    assertEquals(new RecipeFlags(false, true, true), value.flags());
                    assertEquals(0, value.selector());
                    assertEquals(0, value.specialValue());
                    var match = UniversalRecipeMatcher.match(value, List.of(input.orElseThrow(), mould(want.mould())), List.of()).orElseThrow();
                    assertEquals(List.of(new RecipeItemAllocation(0, 0, want.inputCount()), new RecipeItemAllocation(1, 1, 0)), match.itemAllocations());
                }
            }
            // Source fullforge is an amount gate, not a self-target gate; test each condition independently.
            var base = RuleMaterialProfiles.require(MaterialId.gt6Modern(want.rate() == 96 ? "tungsten" : "plastic"));
            if (want.notSmithable()) {
                var nonSmithable = new java.util.HashSet<>(base.properties());
                nonSmithable.remove("SMITHABLE");
                base = changed(base, nonSmithable, base.forging());
            }
            assertTrue(template.condition().test(base));
            var anti = new java.util.HashSet<>(base.properties());
            anti.add("ANTIMATTER");
            assertFalse(template.condition().test(changed(base, anti, base.forging())));
            var disabled = new java.util.HashSet<>(base.properties());
            disabled.remove("EXTRUDER");
            assertFalse(template.condition().test(changed(base, disabled, base.forging())));
            assertFalse(template.condition().test(changed(base, base.properties(), new RuleMaterialTarget(base.materialId(), new MaterialAmount(U / 2)))));
            assertTrue(template.condition().test(changed(base, base.properties(), new RuleMaterialTarget(MaterialId.gt6Modern("iron"), MaterialAmount.ONE_WHOLE))));
            if (want.notSmithable()) {
                var smithable = new java.util.HashSet<>(base.properties());
                smithable.add("SMITHABLE");
                assertFalse(template.condition().test(changed(base, smithable, base.forging())));
            }
        }
        assertTrue(executed > 0, "Real profile/template expansion must execute");
        System.out.println("Extrusion prefix source calls=58 templates=" + actual.size() + " realProfileInstances=" + executed);
    }

    private record Expected(int line, String input, long inputUnits, long inputCount,
                            List<PrefixRecipeRule.FormAmount> outputs, int mould, long rate,
                            long duration, boolean notSmithable) {}

    private static Map<String, Expected> expected() throws Exception {
        String source = JavaSourceSanitizer.stripComments(Files.readString(legacy().resolve(
            "src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java")));
        var shapeMatcher = Pattern.compile("IL\\.(Shape_(?:Extruder|SimpleEx)_\\w+)\\s*\\.set\\(addItem\\((\\d+),")
            .matcher(Files.readString(legacy().resolve("src/main/java/gregtech/items/MultiItemTechnological.java")));
        Map<String, Integer> shapes = new LinkedHashMap<>();
        while (shapeMatcher.find()) shapes.put(shapeMatcher.group(1), Integer.parseInt(shapeMatcher.group(2)));
        var lines = source.split("\\R");
        Map<String, Expected> result = new LinkedHashMap<>();
        int calls = 0;
        for (int index = 738; index < lines.length; index++) {
            var call = Pattern.compile("addExtruderRecipe\\(tInput,\\s*(\\w+)\\s*,\\s*([TF]),\\s*IL\\.(Shape_\\w+)\\s*\\.get\\(0\\)(, SMITHABLE.NOT)?\\);").matcher(lines[index]);
            if (!call.find()) continue;
            calls++;
            boolean hot = call.group(2).equals("T");
            var output = CONTENT.forms().stream().filter(form -> form.legacyId().equals(call.group(1))).findFirst().orElseThrow();
            long outputUnits = units(output.materialAmountExpression());
            for (var input : CONTENT.activeForms()) {
                if (input.legacyTags().stream().noneMatch((hot ? NORMAL_TAGS : SIMPLE_TAGS)::contains)) continue;
                if (input.legacyId().equals(output.legacyId())) continue;
                long inputUnits = units(input.materialAmountExpression());
                long inputCount = outputUnits > inputUnits ? (outputUnits + inputUnits - 1) / inputUnits : 1;
                long ratio = outputUnits > inputUnits ? 1 : inputUnits / outputUnits;
                if (inputCount > 64 || ratio < 1) continue;
                var outputs = ratio > 64
                    ? List.of(new PrefixRecipeRule.FormAmount(output.path(), outputUnits, 64),
                        new PrefixRecipeRule.FormAmount(output.path(), outputUnits, Math.max(1, Math.min(64, ratio - 64))))
                    : List.of(new PrefixRecipeRule.FormAmount(output.path(), outputUnits, ratio));
                for (long rate : hot ? List.of(96L, 16L) : List.of(16L)) {
                    long duration = rate == 96 ? 0 : (outputUnits * ratio * 64 + U - 1) / U;
                    var want = new Expected(index + 1, input.path(), inputUnits, inputCount, outputs,
                        shapes.get(call.group(3)), rate, duration, call.group(4) != null);
                    assertNull(result.put(key(index + 1, input.path(), rate), want));
                }
            }
        }
        assertEquals(58, calls, "Both complete29-shape source loops");
        return result;
    }

    private static boolean allowed(Expected expected, RuleMaterialProfile profile) {
        return !profile.hasProperty("ANTIMATTER") && profile.hasProperty("EXTRUDER")
            && profile.hasProperty("EXTRUDER_SIMPLE") == (expected.rate() == 16)
            && profile.forging().amount().units() >= U
            && (!expected.notSmithable() || !profile.hasProperty("SMITHABLE"));
    }

    private static RuleMaterialProfile changed(RuleMaterialProfile base, Set<String> properties, RuleMaterialTarget forging) {
        return new RuleMaterialProfile(base.materialId(), base.toolQuality(), base.meltingPointKelvin(), base.boilingPointKelvin(),
            base.gramsPerCubicCentimeter(), properties, forging, base.pulverizing(), base.smelting(), base.solidifying(), base.crushing());
    }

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

    private static long units(String expression) {
        // OP233 toolHeadFile uses 3 *U2, while other forms put the multiplier after U.
        var matcher = Pattern.compile("(?:(\\d+)\\*)?U(\\d+)?(?:\\*(\\d+))?").matcher(expression.replaceAll("\\s+", ""));
        assertTrue(matcher.matches(), "Unsupported pinned amount " + expression);
        return U / (matcher.group(2) == null ? 1 : Long.parseLong(matcher.group(2)))
            * (matcher.group(1) == null ? 1 : Long.parseLong(matcher.group(1)))
            * (matcher.group(3) == null ? 1 : Long.parseLong(matcher.group(3)));
    }

    private static String key(int line, String input, long rate) { return line + "/" + input + "/" + rate; }
    private static RecipeItemStack mould(int id) { return item("gt6modern:standalone_multi_item_technological_" + id, 1); }
    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
    private static Path legacy() { return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference"); }
}
