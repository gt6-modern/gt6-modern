// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.rule.AnvilShreddingRuleDefinitions;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule;
import org.gt6modern.core.recipe.rule.WelderRuleDefinitions;
import org.junit.jupiter.api.Test;

/** Additional source-table oracle after the independently tested family behavior, not retroactive RED. */
class WelderShreddingSourceParityTest {
    @Test void sixteenShreddingAndFortySixWelderCallsPreserveTheirCompletePrefixArguments() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        String source = JavaSourceSanitizer.stripComments(Files.readString(Path.of(
            System.getProperty("gt6modern.handlerLegacyRoot")).resolve(FormingRuleCatalog.LEGACY_SOURCE)));
        var calls = Pattern.compile("RM\\.(Anvil|Welder)\\s*\\.add\\(new RecipeMapHandlerPrefix(Shredding)?\\(")
            .matcher(source);
        int shredding = 0, welding = 0;
        while (calls.find()) {
            boolean shred = calls.group(2) != null;
            if (!shred && calls.group(1).equals("Anvil")) continue;
            int line = (int) source.substring(0, calls.start()).chars().filter(value -> value == '\n').count() + 1;
            int open = calls.end() - 1;
            var args = LegacyRecipeCatalogGenerator.splitArguments(source.substring(open + 1,
                LegacyRecipeCatalogGenerator.closeParen(source, open)));
            var definition = shred ? AnvilShreddingRuleDefinitions.all().stream()
                .filter(rule -> rule.sourceLine() == line).findFirst().orElseThrow()
                : WelderRuleDefinitions.all().stream().filter(rule -> rule.source().sourceLine() == line)
                    .findFirst().orElseThrow().source();
            var rule = definition.template();
            boolean shortCall = args.size() == 15;
            assertTrue(shortCall || args.size() == 19, "Known prefix constructor at " + line);
            assertEquals(forms(args, shortCall ? new int[]{0} : new int[]{0,2}), rule.inputs(), "inputs " + line);
            assertEquals(forms(args, shortCall ? new int[]{7} : new int[]{9,11}), rule.outputs(), "outputs " + line);
            int energy = shortCall ? 3 : 5;
            assertEquals(number(args.get(energy)), rule.energy().unitsPerTick());
            assertEquals(number(args.get(energy + 1)), rule.durationTicks());
            assertEquals(number(args.get(energy + 2)), rule.multiplier());
            assertEquals("NF", args.get(shortCall ? 2 : 4));
            assertEquals("NF", args.get(shortCall ? 6 : 8));
            assertEquals(List.of(), rule.fluidInputsPerUnit());
            assertEquals(List.of(), rule.fluidOutputsPerUnit());
            assertEquals(args.get(args.size() - 2).equals("T"), rule.flatFluidCosts());
            assertEquals(args.get(args.size() - 3).equals("T"), rule.pulverizedRemains());
            assertEquals(args.getLast().replaceAll("\\s+", ""), definition.conditionSource().replaceAll("\\s+", ""));
            assertEquals(shred ? PrefixRecipeRule.Transform.PULVERIZING : PrefixRecipeRule.Transform.IDENTITY, rule.transform());
            assertEquals(List.of(), rule.additionalOutputs());
            if (shred) {
                assertEquals("ST.emptySlot()", args.get(13));
                assertEquals(1, rule.additionalInputs().size());
                assertInstanceOf(RecipeItemSelector.EmptySlot.class, rule.additionalInputs().getFirst().selector());
                assertEquals(0, rule.additionalInputs().getFirst().itemCount());
                shredding++;
            } else {
                assertEquals(List.of(), rule.additionalInputs());
                var selector = Pattern.compile("ST\\.tag\\(\\s*(\\d+)\\)").matcher(args.get(shortCall ? 9 : 13));
                int expected = selector.matches() ? Integer.parseInt(selector.group(1)) : 0;
                assertEquals(expected, WelderRuleDefinitions.all().stream().filter(entry -> entry.source().sourceLine() == line)
                    .findFirst().orElseThrow().selector());
                welding++;
            }
        }
        assertEquals(16, shredding);
        assertEquals(46, welding);
    }
    private static List<PrefixRecipeRule.FormAmount> forms(List<String> args, int[] indices) {
        var result = new ArrayList<PrefixRecipeRule.FormAmount>();
        for (int index : indices) {
            if (args.get(index).equals("null")) continue;
            var form = CompleteContentCatalog.loadDefault().forms().stream()
                .filter(entry -> entry.legacyId().equals(args.get(index))).findFirst().orElseThrow();
            result.add(new PrefixRecipeRule.FormAmount(form.path(), number(form.materialAmountExpression()),
                Long.parseLong(args.get(index + 1))));
        }
        return List.copyOf(result);
    }
    private static long number(String expression) {
        long total = 0;
        for (String term : expression.replace(" ", "").split("\\+")) {
            var parts = term.split("(?=[*/])|(?<=[*/])");
            long value = literal(parts[0]);
            for (int index = 1; index < parts.length; index += 2) {
                value = parts[index].equals("*")
                    ? value * literal(parts[index + 1])
                    : value / literal(parts[index + 1]);
            }
            total += value;
        }
        return total;
    }
    private static long literal(String value) {
        if (value.equals("U")) return MaterialAmount.UNITS_PER_WHOLE;
        if (value.startsWith("U")) return MaterialAmount.UNITS_PER_WHOLE / Long.parseLong(value.substring(1));
        return Long.parseLong(value);
    }
}
