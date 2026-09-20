// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.MetalWorkingRuleDefinitions;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule;
import org.junit.jupiter.api.Test;

class MetalWorkingSourceParityTest {
    @Test
    void everySourceTemplateRetainsItsFormsCountsPredicatesAndArithmetic() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        String source = JavaSourceSanitizer.stripComments(Files.readString(Path.of(
            System.getProperty("gt6modern.handlerLegacyRoot")).resolve(FormingRuleCatalog.LEGACY_SOURCE)));
        var calls = Pattern.compile("RM\\.(Wiremill|RollBender|ClusterMill|RollFormer|Lathe|Sharpening)\\s*\\.add\\(new RecipeMapHandlerPrefix\\(")
            .matcher(source);
        var definitions = MetalWorkingRuleDefinitions.all();
        var catalog = CompleteContentCatalog.loadDefault();
        int count = 0;
        while (calls.find()) {
            int line = (int) source.substring(0, calls.start()).chars().filter(value -> value == '\n').count() + 1;
            int open = calls.end() - 1;
            int close = LegacyRecipeCatalogGenerator.closeParen(source, open);
            var args = LegacyRecipeCatalogGenerator.splitArguments(source.substring(open + 1, close));
            var definition = definitions.stream().filter(entry -> entry.sourceLine() == line).findFirst().orElseThrow();
            var rule = definition.template();
            assertEquals("RM." + calls.group(1) + ".add", definition.legacySymbol());
            assertEquals(args.get(14).replaceAll("\\s+", ""), definition.conditionSource().replaceAll("\\s+", ""));
            assertEquals(List.of(form(catalog, args.get(0), args.get(1))), rule.inputs());
            assertEquals(List.of(form(catalog, args.get(7), args.get(8))), rule.outputs());
            assertEquals(number(args.get(3)), rule.energy().unitsPerTick());
            assertEquals(number(args.get(4)), rule.durationTicks());
            assertEquals(number(args.get(5)), rule.multiplier());
            assertEquals(args.get(12).equals("T"), rule.pulverizedRemains());
            assertEquals(args.get(13).equals("T"), rule.flatFluidCosts());
            assertEquals(PrefixRecipeRule.Transform.IDENTITY, rule.transform());
            assertEquals(List.of(), rule.additionalInputs());
            assertEquals(List.of(), rule.additionalOutputs());
            String tail = source.substring(close + 1, source.indexOf(';', close));
            assertEquals(tail.contains(".chances(10000, 7500)") ? List.of(10000, 7500) : List.of(10000), rule.chances());
            count++;
        }
        assertEquals(62, count);
        assertEquals(count, definitions.size());
    }

    private static PrefixRecipeRule.FormAmount form(CompleteContentCatalog catalog, String legacyId, String count) {
        var form = catalog.activeForms().stream().filter(entry -> entry.legacyId().equals(legacyId)).findFirst().orElseThrow();
        return new PrefixRecipeRule.FormAmount(form.path(), new MaterialAmount(number(form.materialAmountExpression())), number(count));
    }

    /** Independent arithmetic for the pinned integer expressions, including toolhead subtraction. */
    private static long number(String expression) {
        var terms = Pattern.compile("([+-]?)([^+-]+)").matcher(expression.replaceAll("\\s+", ""));
        long result = 0;
        while (terms.find()) {
            String[] factors = terms.group(2).split("(?=[*/])|(?<=[*/])");
            long term = literal(factors[0]);
            for (int index = 1; index < factors.length; index += 2) {
                term = factors[index].equals("*") ? term * literal(factors[index + 1]) : term / literal(factors[index + 1]);
            }
            result += terms.group(1).equals("-") ? -term : term;
        }
        return result;
    }

    private static long literal(String token) {
        if (token.equals("U")) return MaterialAmount.UNITS_PER_WHOLE;
        if (token.startsWith("U")) return MaterialAmount.UNITS_PER_WHOLE / Long.parseLong(token.substring(1));
        return Long.parseLong(token);
    }
}
