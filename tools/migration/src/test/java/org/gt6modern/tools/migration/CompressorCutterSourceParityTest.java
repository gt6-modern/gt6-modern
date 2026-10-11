// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.recipe.rule.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CompressorCutterSourceParityTest {
    private static final long U = 648648000L;
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    // Missing any of16 owned calls, changed recipe units/work, or registry-based gem exclusion must fail.
    @Test void compressorPreservesAllOwnedCallsAndTheirSourceConditions() throws Exception {
        var sourceCalls = calls("Compressor", 217, 244);
        assertEquals(24, sourceCalls.size());
        var definitions = CompressorRuleDefinitions.all();
        assertEquals(16, definitions.size(), "All16 owned Compressor calls must exist");
        for (var call : sourceCalls) {
            if (call.line() >= 235) continue;
            var definition = definitions.stream().filter(value -> value.sourceLine() == call.line()).findFirst().orElseThrow();
            var rule = definition.template();
            common(call, rule, 1);
            assertEquals(call.args().get(14).replaceAll("\\s+", ""), definition.conditionSource().replaceAll("\\s+", ""));
            for (String name : List.of("copper", "tungsten", "diamond", "sapphire", "ice", "glass")) {
                var material = RuleMaterialProfiles.require(MaterialId.gt6Modern(name));
                boolean easy = material.hasProperty("FURNACE") || material.hasProperty("SOFT");
                boolean permitted = !material.hasProperty("ANTIMATTER") && !material.hasProperty("COATED")
                    && easy == (call.line() >= 226);
                if (call.args().get(0).equals("dust")) {
                    boolean crystals = material.hasProperty("GEMS") && material.hasProperty("TRANSPARENT")
                        && material.hasProperty("CRYSTAL") && !material.hasProperty("PEARL");
                    boolean forcedBoule = java.util.stream.Stream.concat(RuleMaterialProfiles.members("Sapphire").stream(),
                        RuleMaterialProfiles.members("Hexorium").stream()).anyMatch(profile -> profile.materialId().equals(material.materialId()));
                    permitted &= !material.hasProperty("LAYERED") && !name.equals("ice") && !crystals && !forcedBoule;
                }
                assertEquals(permitted, rule.condition().test(material), "Compressor predicate " + call.line() + "/" + name);
                var input = descriptor(material.materialId(), rule.inputs().getFirst().formPath(), rule.inputs().getFirst().count());
                var output = descriptor(material.materialId(), rule.outputs().getFirst().formPath(), rule.outputs().getFirst().count());
                var expanded = rule.expand(material, CatalogRecipeFormResolver::resolve, RuleMaterialProfiles::require);
                assertEquals(permitted && input.isPresent() && output.isPresent(), expanded.isPresent());
                if (expanded.isPresent()) {
                    var recipe = expanded.orElseThrow();
                    assertEquals(List.of(output.orElseThrow()), recipe.itemOutputs());
                    long amount = Math.max(rule.inputs().getFirst().sourceUnits() * rule.inputs().getFirst().count(),
                        rule.outputs().getFirst().sourceUnits() * rule.outputs().getFirst().count());
                    long ticks = number(call.args().get(4));
                    if (ticks == 0) ticks = (amount * 256 * (1 + material.toolQuality()) + U - 1) / U;
                    assertEquals(ticks, recipe.durationTicks());
                    assertEquals(new RecipeFlags(false, true, true), recipe.flags());
                    assertEquals(rule.inputs().getFirst().count(), UniversalRecipeMatcher.match(recipe,
                        List.of(input.orElseThrow()), List.of()).orElseThrow().itemAllocations().getFirst().consumedCount());
                }
            }
        }
    }

    // The source if/else chooses exactly one external provider, never both, preserving each of its four inputs.
    @Test void optionalPlantCompressionRetainsIc2PriorityAndHbmFallback() throws Exception {
        var calls = calls("Compressor", 235, 244);
        assertEquals(8, calls.size());
        var ic2 = item("fixture:ic2_plantball", 37);
        var hbm = item("fixture:hbm_biomass", 19);
        for (boolean firstPresent : List.of(false, true)) for (boolean secondPresent : List.of(false, true)) {
            var definitions = CompressorRuleDefinitions.all(firstPresent ? Optional.of(ic2) : Optional.empty(),
                secondPresent ? Optional.of(hbm) : Optional.empty());
            assertEquals(firstPresent || secondPresent ? 20 : 16, definitions.size());
            var optional = definitions.stream().filter(value -> value.sourceLine() >= 235).toList();
            assertEquals(firstPresent || secondPresent ? 4 : 0, optional.size());
            for (var definition : optional) {
                var call = calls.stream().filter(value -> value.line() == definition.sourceLine()).findFirst().orElseThrow();
                assertEquals(firstPresent, call.line() < 240, "IC2 wins when both providers exist");
                var template = definition.template();
                assertEquals(List.of(form(call.args().get(0), call.args().get(1))), template.inputs());
                assertEquals(List.of(), template.outputs());
                assertEquals(List.of(item((firstPresent ? ic2 : hbm).itemId().toString(), 1)), template.additionalOutputs());
                assertEquals(16, template.durationTicks());
                assertEquals(StarterEnergyTypes.KINETIC_PUSH, template.energy().energyType());
                assertEquals(16, template.energy().unitsPerTick());
            }
        }
    }

    // Every20 call is checked for all four actual fluids; i<4 intentionally excludes the declared LubRoCant.
    @Test void cutterPreservesAllTwentyCallsAcrossTheFourSourceFluids() throws Exception {
        var calls = calls("Cutter", 633, 652);
        assertEquals(20, calls.size());
        var definitions = CutterRuleDefinitions.all();
        assertEquals(80, definitions.size(), "20 Cutter calls times the four available source fluids");
        var fluids = List.of(StarterFluids.WATER,
            CompleteFluidCatalog.loadDefault().resolveLegacyName("spectral_dew").orElseThrow().id(),
            CompleteFluidCatalog.loadDefault().resolveLegacyName("ic2distilledwater").orElseThrow().id(),
            CompleteFluidCatalog.loadDefault().resolveLegacyName("lubricant").orElseThrow().id());
        int[] multipliers = {4, 4, 3, 1};
        for (var call : calls) for (int fluid = 0; fluid < 4; fluid++) {
            FluidId fluidId = fluids.get(fluid);
            var rule = definitions.stream().filter(value -> value.sourceLine() == call.line())
                .map(AnvilRuleDefinitions.SourceRule::template)
                .filter(value -> value.fluidInputsPerUnit().getFirst().fluidId().equals(fluidId)).findFirst().orElseThrow();
            common(call, rule, multipliers[fluid]);
            long volume = number(call.args().get(4).replace("tMultiplier[i]", String.valueOf(multipliers[fluid])));
            assertEquals(List.of(new FluidVolume(fluidId, volume)), rule.fluidInputsPerUnit());
            for (String name : List.of("copper", "tungsten", "diamond")) {
                var profile = RuleMaterialProfiles.require(MaterialId.gt6Modern(name));
                assertTrue(rule.condition().test(profile));
                var input = descriptor(profile.materialId(), rule.inputs().getFirst().formPath(), 1);
                var output = descriptor(profile.materialId(), rule.outputs().getFirst().formPath(), rule.outputs().getFirst().count());
                var expanded = rule.expand(profile, CatalogRecipeFormResolver::resolve, RuleMaterialProfiles::require);
                assertEquals(input.isPresent() && output.isPresent(), expanded.isPresent());
                if (expanded.isEmpty()) continue;
                var recipe = expanded.orElseThrow();
                var consumed = List.of(new FluidVolume(fluidId, volume * (1 + profile.toolQuality())));
                assertEquals(consumed, recipe.fluidInputs());
                var match = UniversalRecipeMatcher.match(recipe, List.of(input.orElseThrow()), consumed).orElseThrow();
                assertEquals(consumed, match.consumedFluids());
                assertEquals(1, match.itemAllocations().getFirst().consumedCount());
                assertEquals(output.orElseThrow(), recipe.itemOutputs().getFirst());
                long remainder = rule.inputs().getFirst().sourceUnits()
                    - rule.outputs().getFirst().sourceUnits() * rule.outputs().getFirst().count();
                long dustUnits = remainder * profile.pulverizing().amount().units() / U;
                if (dustUnits >= U / 72) {
                    String dust = dustUnits == U ? "dust" : dustUnits == U / 9 ? "dust_tiny" : "dust_div72";
                    long count = dust.equals("dust_div72") ? dustUnits / (U / 72) : 1;
                    assertEquals(List.of(output.orElseThrow(), descriptor(profile.pulverizing().materialId(), dust, count).orElseThrow()), recipe.itemOutputs());
                } else assertEquals(List.of(output.orElseThrow()), recipe.itemOutputs());
                assertEquals(java.util.Collections.nCopies(recipe.itemOutputs().size(), 10000), recipe.outputChances());
                assertEquals(new RecipeFlags(false, true, true), recipe.flags());
                assertEquals(volume, recipe.durationTicks());
            }
        }
    }

    private static void common(Call call, PrefixRecipeRule rule, int multiplier) {
        var a = call.args();
        assertEquals(List.of(form(a.get(0), a.get(1))), rule.inputs());
        assertEquals(List.of(form(a.get(7), a.get(8))), rule.outputs());
        assertEquals(number(a.get(3)), rule.energy().unitsPerTick());
        assertEquals(call.map().equals("Cutter") ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH, rule.energy().energyType());
        assertEquals(RecipeMapId.gt6Modern(call.map().toLowerCase(java.util.Locale.ROOT)), rule.map());
        assertEquals(number(a.get(4).replace("tMultiplier[i]", String.valueOf(multiplier))), rule.durationTicks());
        assertEquals(number(a.get(5)), rule.multiplier());
        assertEquals(a.get(12).equals("T"), rule.pulverizedRemains());
        assertEquals(a.get(13).equals("T"), rule.flatFluidCosts());
        assertEquals(PrefixRecipeRule.Transform.IDENTITY, rule.transform());
        assertTrue(rule.additionalInputs().isEmpty());
        assertTrue(rule.additionalOutputs().isEmpty());
        assertTrue(rule.fluidOutputsPerUnit().isEmpty());
    }

    private record Call(int line, String map, List<String> args) {}
    private static List<Call> calls(String map, int from, int to) throws Exception {
        String[] lines = JavaSourceSanitizer.stripComments(Files.readString(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java"))).split("\\R");
        var result = new java.util.ArrayList<Call>();
        for (int index = from - 1; index < to; index++) {
            int prefix = lines[index].indexOf("new RecipeMapHandlerPrefix(");
            if (prefix < 0) continue;
            int open = lines[index].indexOf('(', prefix);
            var args = LegacyRecipeCatalogGenerator.splitArguments(lines[index].substring(open + 1,
                LegacyRecipeCatalogGenerator.closeParen(lines[index], open))).stream().map(String::trim).toList();
            assertEquals(15, args.size());
            result.add(new Call(index + 1, map, args));
        }
        return result;
    }
    private static PrefixRecipeRule.FormAmount form(String legacy, String count) {
        var form = CONTENT.forms().stream().filter(value -> value.legacyId().equals(legacy)).findFirst().orElseThrow();
        return new PrefixRecipeRule.FormAmount(form.path(), number(form.materialAmountExpression()), number(count));
    }
    private static long number(String expression) {
        String[] values = expression.replaceAll("\\s+", "").split("(?=[*/])|(?<=[*/])");
        long result = literal(values[0]);
        for (int index = 1; index < values.length; index += 2)
            result = values[index].equals("*") ? result * literal(values[index + 1]) : result / literal(values[index + 1]);
        return result;
    }
    private static long literal(String token) { return token.equals("U") ? U : token.startsWith("U") ? U / Long.parseLong(token.substring(1)) : Long.parseLong(token); }
    private static Optional<RecipeItemStack> descriptor(MaterialId material, String path, long count) {
        if (material.equals(MaterialId.gt6Modern("glass")) && Set.of("plate", "plate_gem").contains(path)) return Optional.of(item("minecraft:glass_pane", count));
        if (material.equals(MaterialId.gt6Modern("diamond")) && path.equals("gem")) return Optional.of(item("minecraft:diamond", count));
        if (!CONTENT.supports(material, path)) return Optional.empty();
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\"");
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + path), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty()));
    }
    private static RecipeItemStack item(String id, long count) { return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty()); }
}
